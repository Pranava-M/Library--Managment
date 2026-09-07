package com.library.service;

import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.model.*;
import com.library.repository.*;
import com.library.util.Dates;
import com.library.util.Money;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * The heart of the system: issuing, returning, renewing, reserving and fining.
 * Every rule that decides whether a member may take a book home lives here.
 */
public class CirculationService {

    /** A member owing more than this cannot borrow again until they settle up. */
    public static final double FINE_BORROWING_LIMIT = 200.0;

    /** Days a member has to collect a title once their reservation becomes ready. */
    public static final int RESERVATION_PICKUP_DAYS = 3;

    private final BookRepository books;
    private final MemberRepository members;
    private final LoanRepository loans;
    private final ReservationRepository reservations;
    private final PaymentRepository payments;
    private final NotificationService notifier;
    private final AuditService audit;

    public CirculationService(BookRepository books, MemberRepository members, LoanRepository loans,
                              ReservationRepository reservations, PaymentRepository payments,
                              NotificationService notifier, AuditService audit) {
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.reservations = reservations;
        this.payments = payments;
        this.notifier = notifier;
        this.audit = audit;
    }

    // ------------------------------------------------------------------ issue

    /** Checks every borrowing rule and explains the first one that fails. */
    public void assertCanBorrow(Member member, Book book) {
        if (!member.isActive()) {
            throw new BusinessRuleException(member.getFullName() + "'s account is deactivated.");
        }
        if (member.isMembershipExpired()) {
            throw new BusinessRuleException(member.getFullName() + "'s membership expired on "
                    + Dates.format(member.getMembershipExpiry()) + ".");
        }
        if (book.isReferenceOnly()) {
            throw new BusinessRuleException("\"" + book.getTitle() + "\" is reference only and cannot leave the library.");
        }
        int held = loans.findOpenByMember(member.getId()).size();
        if (held >= member.getMaxBooks()) {
            throw new BusinessRuleException(member.getFullName() + " already holds " + held
                    + " books, the limit for a " + member.getType().label() + ".");
        }
        if (member.getOutstandingFine() > FINE_BORROWING_LIMIT) {
            throw new BusinessRuleException(member.getFullName() + " owes " + Money.format(member.getOutstandingFine())
                    + ", above the " + Money.format(FINE_BORROWING_LIMIT) + " borrowing limit.");
        }
        boolean alreadyHasCopy = loans.findOpenByMember(member.getId()).stream()
                .anyMatch(l -> l.getIsbn().equals(book.getIsbn()));
        if (alreadyHasCopy) {
            throw new BusinessRuleException(member.getFullName() + " already has a copy of this title.");
        }
        if (book.getAvailableCopies() <= 0) {
            throw new BusinessRuleException("No copies of \"" + book.getTitle() + "\" are on the shelf. Place a reservation instead.");
        }
        // A copy waiting for the head of the reservation queue may not be given to anyone else.
        Optional<Reservation> ready = reservations.queueFor(book.getIsbn()).stream()
                .filter(r -> r.getStatus() == ReservationStatus.READY)
                .findFirst();
        if (ready.isPresent() && !ready.get().getMemberId().equals(member.getId())) {
            throw new BusinessRuleException("The available copy is being held for reservation "
                    + ready.get().getId() + ".");
        }
    }

    public Loan issue(String memberId, String isbn, String actorId) {
        Member member = members.findById(memberId).orElseThrow(() -> new NotFoundException("Member", memberId));
        Book book = books.findById(isbn).orElseThrow(() -> new NotFoundException("Book", isbn));
        assertCanBorrow(member, book);

        LocalDate today = Dates.today();
        Loan loan = new Loan(loans.nextId(), isbn, memberId, today, today.plusDays(member.getType().loanDays()));
        loan.setIssuedBy(actorId);
        book.checkOut();

        books.save(book);
        loans.save(loan);

        // Issuing to the member who reserved the title closes their reservation.
        reservations.queueFor(isbn).stream()
                .filter(r -> r.getMemberId().equals(memberId))
                .findFirst()
                .ifPresent(r -> {
                    r.setStatus(ReservationStatus.FULFILLED);
                    reservations.save(r);
                    resequenceQueue(isbn);
                });

        notifier.push(memberId, NotificationType.SYSTEM, "Book issued",
                "\"" + book.getTitle() + "\" is due on " + Dates.format(loan.getDueDate()) + ".", loan.getId());
        audit.record(actorId, "ISSUE", "Loan", loan.getId(),
                book.getTitle() + " to " + member.getFullName() + ", due " + Dates.format(loan.getDueDate()));
        return loan;
    }

    // ----------------------------------------------------------------- return

    public Loan returnBook(String loanId, String actorId, LoanStatus condition) {
        Loan loan = getLoan(loanId);
        if (!loan.isOpen()) {
            throw new BusinessRuleException("Loan " + loanId + " was already closed on "
                    + Dates.format(loan.getReturnDate()) + ".");
        }
        Member member = members.findById(loan.getMemberId())
                .orElseThrow(() -> new NotFoundException("Member", loan.getMemberId()));
        Book book = books.findById(loan.getIsbn())
                .orElseThrow(() -> new NotFoundException("Book", loan.getIsbn()));

        loan.setReturnDate(Dates.today());
        loan.setReturnedTo(actorId);

        double fine = calculateFine(loan, member, book);
        if (condition == LoanStatus.LOST) {
            fine += book.getPrice() > 0 ? book.getPrice() : 500;
            loan.setStatus(LoanStatus.LOST);
            book.setTotalCopies(Math.max(0, book.getTotalCopies() - 1));
        } else if (condition == LoanStatus.DAMAGED) {
            fine += (book.getPrice() > 0 ? book.getPrice() : 500) * 0.25;
            loan.setStatus(LoanStatus.DAMAGED);
            book.checkIn();
        } else {
            loan.setStatus(LoanStatus.RETURNED);
            book.checkIn();
        }

        loan.setFine(Money.round(fine));
        if (fine > 0) {
            member.addFine(loan.getFineDue());
            notifier.push(member.getId(), NotificationType.FINE, "Fine of " + Money.format(loan.getFineDue()),
                    "Loan " + loan.getId() + " was returned " + loan.getDaysOverdue() + " day(s) late.", loan.getId());
        }

        books.save(book);
        loans.save(loan);
        members.save(member);

        promoteQueue(book, actorId);

        audit.record(actorId, "RETURN", "Loan", loan.getId(),
                book.getTitle() + " returned by " + member.getFullName()
                        + (fine > 0 ? ", fine " + Money.format(fine) : ", no fine"));
        return loan;
    }

    /**
     * Fine = days late beyond the member's grace period multiplied by the daily
     * rate for their category, never exceeding the replacement price of the book.
     */
    public double calculateFine(Loan loan, Member member, Book book) {
        long late = loan.getDaysOverdue() - member.getType().graceDays();
        if (late <= 0) return 0;
        double fine = late * member.getType().finePerDay();
        double cap = book != null && book.getPrice() > 0 ? book.getPrice() : Double.MAX_VALUE;
        return Money.round(Math.min(fine, cap));
    }

    public double projectedFine(Loan loan) {
        Member m = members.findById(loan.getMemberId()).orElse(null);
        Book b = books.findById(loan.getIsbn()).orElse(null);
        return m == null ? 0 : calculateFine(loan, m, b);
    }

    // ------------------------------------------------------------------ renew

    public Loan renew(String loanId, String actorId) {
        Loan loan = getLoan(loanId);
        if (!loan.isOpen()) throw new BusinessRuleException("Only an open loan can be renewed.");
        Member member = members.findById(loan.getMemberId())
                .orElseThrow(() -> new NotFoundException("Member", loan.getMemberId()));

        if (loan.getRenewals() >= member.getType().maxRenewals()) {
            throw new BusinessRuleException("A " + member.getType().label() + " may renew a loan only "
                    + member.getType().maxRenewals() + " time(s).");
        }
        if (loan.isOverdue()) {
            throw new BusinessRuleException("Loan " + loanId + " is overdue and must be returned before renewal.");
        }
        if (!reservations.queueFor(loan.getIsbn()).isEmpty()) {
            throw new BusinessRuleException("Another member is waiting for this title, so it cannot be renewed.");
        }

        loan.setDueDate(loan.getDueDate().plusDays(member.getType().loanDays()));
        loan.incrementRenewals();
        loans.save(loan);

        notifier.push(member.getId(), NotificationType.SYSTEM, "Loan renewed",
                "Loan " + loan.getId() + " now falls due on " + Dates.format(loan.getDueDate()) + ".", loan.getId());
        audit.record(actorId, "RENEW", "Loan", loan.getId(),
                "Renewal " + loan.getRenewals() + ", new due date " + Dates.format(loan.getDueDate()));
        return loan;
    }

    public void markLost(String loanId, String actorId) {
        returnBook(loanId, actorId, LoanStatus.LOST);
    }

    // ----------------------------------------------------------- reservations

    public Reservation reserve(String memberId, String isbn, String actorId) {
        Member member = members.findById(memberId).orElseThrow(() -> new NotFoundException("Member", memberId));
        Book book = books.findById(isbn).orElseThrow(() -> new NotFoundException("Book", isbn));

        if (book.isReferenceOnly()) throw new BusinessRuleException("Reference titles cannot be reserved.");
        if (book.getAvailableCopies() > 0) {
            throw new BusinessRuleException("\"" + book.getTitle() + "\" is on the shelf, so it can be borrowed directly.");
        }
        if (reservations.hasPending(isbn, memberId)) {
            throw new BusinessRuleException(member.getFullName() + " already has a reservation for this title.");
        }
        boolean holdsCopy = loans.findOpenByMember(memberId).stream().anyMatch(l -> l.getIsbn().equals(isbn));
        if (holdsCopy) throw new BusinessRuleException("This member already holds a copy of the title.");

        int position = reservations.queueFor(isbn).size() + 1;
        Reservation reservation = new Reservation(reservations.nextId(), isbn, memberId, position);
        reservations.save(reservation);

        notifier.push(memberId, NotificationType.SYSTEM, "Reservation placed",
                "You are number " + position + " in the queue for \"" + book.getTitle() + "\".", reservation.getId());
        audit.record(actorId, "RESERVE", "Reservation", reservation.getId(),
                book.getTitle() + " for " + member.getFullName() + ", position " + position);
        return reservation;
    }

    public void cancelReservation(String reservationId, String actorId) {
        Reservation r = reservations.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation", reservationId));
        r.setStatus(ReservationStatus.CANCELLED);
        reservations.save(r);
        resequenceQueue(r.getIsbn());
        audit.record(actorId, "CANCEL_RESERVATION", "Reservation", reservationId, "Cancelled");
    }

    /** When a copy comes back, the head of the queue is notified and given a pickup window. */
    private void promoteQueue(Book book, String actorId) {
        if (book.getAvailableCopies() <= 0) return;
        reservations.nextInQueue(book.getIsbn()).ifPresent(next -> {
            next.setStatus(ReservationStatus.READY);
            next.setReadyOn(Dates.today());
            next.setExpiresOn(Dates.today().plusDays(RESERVATION_PICKUP_DAYS));
            reservations.save(next);
            notifier.push(next.getMemberId(), NotificationType.RESERVATION_READY,
                    "\"" + book.getTitle() + "\" is ready",
                    "Collect it before " + Dates.format(next.getExpiresOn()) + " or the hold expires.",
                    next.getId());
            audit.record(actorId, "RESERVATION_READY", "Reservation", next.getId(), book.getTitle());
        });
    }

    /** Drops expired holds and renumbers the queue. Called by the maintenance sweep. */
    public int expireStaleReservations(String actorId) {
        int expired = 0;
        for (Reservation r : reservations.findPending()) {
            if (r.getStatus() == ReservationStatus.READY && r.getExpiresOn() != null
                    && r.getExpiresOn().isBefore(Dates.today())) {
                r.setStatus(ReservationStatus.EXPIRED);
                reservations.save(r);
                resequenceQueue(r.getIsbn());
                books.findById(r.getIsbn()).ifPresent(b -> promoteQueue(b, actorId));
                audit.record(actorId, "RESERVATION_EXPIRED", "Reservation", r.getId(), "Pickup window elapsed");
                expired++;
            }
        }
        return expired;
    }

    private void resequenceQueue(String isbn) {
        List<Reservation> queue = reservations.queueFor(isbn);
        for (int i = 0; i < queue.size(); i++) {
            Reservation r = queue.get(i);
            r.setQueuePosition(i + 1);
        }
        reservations.saveAll(queue);
    }

    // ------------------------------------------------------------------ fines

    public Payment payFine(String memberId, String loanId, double amount, String method, String actorId) {
        Member member = members.findById(memberId).orElseThrow(() -> new NotFoundException("Member", memberId));
        if (amount <= 0) throw new BusinessRuleException("The amount must be greater than zero.");
        if (amount > member.getOutstandingFine() + 0.001) {
            throw new BusinessRuleException(member.getFullName() + " owes only "
                    + Money.format(member.getOutstandingFine()) + ".");
        }
        applyToLoans(memberId, loanId, amount);
        member.reduceFine(amount);
        members.save(member);

        Payment payment = new Payment(payments.nextId(), memberId, loanId == null ? "" : loanId, Money.round(amount));
        payment.setMethod(method == null ? "CASH" : method);
        payment.setCollectedBy(actorId);
        payments.save(payment);

        notifier.push(memberId, NotificationType.FINE, "Payment received",
                Money.format(amount) + " received. Balance: " + Money.format(member.getOutstandingFine()) + ".",
                payment.getId());
        audit.record(actorId, "PAYMENT", "Payment", payment.getId(),
                Money.format(amount) + " from " + member.getFullName());
        return payment;
    }

    public Payment waiveFine(String memberId, double amount, String reason, String actorId) {
        Member member = members.findById(memberId).orElseThrow(() -> new NotFoundException("Member", memberId));
        if (amount > member.getOutstandingFine() + 0.001) {
            throw new BusinessRuleException("Cannot waive more than the outstanding balance.");
        }
        applyToLoans(memberId, null, amount);
        member.reduceFine(amount);
        members.save(member);

        Payment payment = new Payment(payments.nextId(), memberId, "", Money.round(amount));
        payment.setWaiver(true);
        payment.setMethod("WAIVER");
        payment.setCollectedBy(actorId);
        payment.setRemarks(reason == null ? "" : reason);
        payments.save(payment);

        audit.record(actorId, "WAIVER", "Payment", payment.getId(),
                Money.format(amount) + " waived for " + member.getFullName() + " (" + reason + ")");
        return payment;
    }

    /** Spreads a payment across the member's unpaid loans, oldest first. */
    private void applyToLoans(String memberId, String preferredLoanId, double amount) {
        double remaining = amount;
        List<Loan> unpaid = loans.findWhere(l -> l.getMemberId().equals(memberId) && l.getFineDue() > 0.001);
        if (preferredLoanId != null && !preferredLoanId.isBlank()) {
            unpaid = unpaid.stream()
                    .sorted((a, b) -> Boolean.compare(!a.getId().equals(preferredLoanId), !b.getId().equals(preferredLoanId)))
                    .toList();
        }
        for (Loan loan : unpaid) {
            if (remaining <= 0.001) break;
            double take = Math.min(remaining, loan.getFineDue());
            loan.setFinePaid(Money.round(loan.getFinePaid() + take));
            remaining -= take;
            loans.save(loan);
        }
    }

    /**
     * Brings stored loan state in line with today's date: marks open loans overdue
     * and refreshes their running fine. Run at startup and on every dashboard refresh.
     */
    public int refreshOverdueState() {
        int touched = 0;
        for (Loan loan : loans.findOpen()) {
            Member member = members.findById(loan.getMemberId()).orElse(null);
            if (member == null) continue;
            Book book = books.findById(loan.getIsbn()).orElse(null);
            double fine = calculateFine(loan, member, book);
            LoanStatus status = loan.getDaysOverdue() > 0 ? LoanStatus.OVERDUE : LoanStatus.ACTIVE;
            if (loan.getStatus() != status || Math.abs(loan.getFine() - fine) > 0.001) {
                loan.setStatus(status);
                loan.setFine(fine);
                loans.save(loan);
                touched++;
            }
        }
        return touched;
    }

    public Loan getLoan(String loanId) {
        return loans.findById(loanId).orElseThrow(() -> new NotFoundException("Loan", loanId));
    }

    public List<Loan> openLoans() { return loans.findOpen(); }

    public List<Loan> overdueLoans() { return loans.findOverdue(); }

    public List<Reservation> pendingReservations() { return reservations.findPending(); }
}
