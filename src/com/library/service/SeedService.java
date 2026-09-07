package com.library.service;

import com.library.model.*;
import com.library.repository.*;
import com.library.security.PasswordHasher;
import com.library.util.Dates;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Populates an empty installation with a realistic collection, staff and member
 * accounts, and a spread of historic loans so the charts have something to show.
 */
public class SeedService {

    private static final String DEFAULT_PASSWORD = "library123";

    private final BookRepository books;
    private final AuthorRepository authors;
    private final GenreRepository genres;
    private final MemberRepository members;
    private final LoanRepository loans;
    private final ReservationRepository reservations;
    private final PaymentRepository payments;
    private final NotificationRepository notifications;
    private final AuditRepository audit;
    private final Random random = new Random(20250906L);

    public SeedService(BookRepository books, AuthorRepository authors, GenreRepository genres,
                       MemberRepository members, LoanRepository loans, ReservationRepository reservations,
                       PaymentRepository payments, NotificationRepository notifications, AuditRepository audit) {
        this.books = books;
        this.authors = authors;
        this.genres = genres;
        this.members = members;
        this.loans = loans;
        this.reservations = reservations;
        this.payments = payments;
        this.notifications = notifications;
        this.audit = audit;
    }

    public boolean isEmpty() { return members.count() == 0; }

    public void wipe() {
        books.clear();
        authors.clear();
        genres.clear();
        members.clear();
        loans.clear();
        reservations.clear();
        payments.clear();
        notifications.clear();
        audit.clear();
    }

    public void seed() {
        seedGenres();
        List<Author> authorList = seedAuthors();
        seedBooks(authorList);
        List<Member> memberList = seedMembers();
        seedLoans(memberList);
    }

    private void seedGenres() {
        String[][] data = {
                { "Computer Science", "Programming, algorithms, systems and theory" },
                { "Fiction", "Novels and imaginative narrative" },
                { "Science", "Physics, chemistry, biology and mathematics" },
                { "History", "Historical accounts and biography" },
                { "Business", "Management, economics and entrepreneurship" },
                { "Reference", "Dictionaries, handbooks and standards" },
        };
        for (String[] g : data) genres.save(new Genre(genres.nextId(), g[0], g[1]));
    }

    private List<Author> seedAuthors() {
        String[][] data = {
                { "Robert", "Martin", "American" }, { "Joshua", "Bloch", "American" },
                { "Thomas", "Cormen", "American" }, { "Andrew", "Tanenbaum", "Dutch" },
                { "Donald", "Knuth", "American" }, { "Bjarne", "Stroustrup", "Danish" },
                { "Chinua", "Achebe", "Nigerian" }, { "Arundhati", "Roy", "Indian" },
                { "R. K.", "Narayan", "Indian" }, { "George", "Orwell", "British" },
                { "Yuval Noah", "Harari", "Israeli" }, { "Richard", "Feynman", "American" },
                { "Stephen", "Hawking", "British" }, { "Clayton", "Christensen", "American" },
                { "Daniel", "Kahneman", "Israeli" }, { "A. P. J.", "Abdul Kalam", "Indian" },
        };
        List<Author> list = new ArrayList<>();
        for (String[] a : data) {
            Author author = new Author(authors.nextId(), a[0], a[1]);
            author.setNationality(a[2]);
            authors.save(author);
            list.add(author);
        }
        return list;
    }

    private void seedBooks(List<Author> authorList) {
        List<Genre> genreList = genres.sorted();
        // title, isbn, authorIndex, genreName, publisher, year, copies, pages, price
        Object[][] data = {
                { "Clean Code", "9780132350884", 0, "Computer Science", "Prentice Hall", 2008, 4, 464, 3200.0 },
                { "The Clean Coder", "9780137081073", 0, "Computer Science", "Prentice Hall", 2011, 2, 256, 2800.0 },
                { "Effective Java", "9780134685991", 1, "Computer Science", "Addison-Wesley", 2018, 5, 416, 3600.0 },
                { "Introduction to Algorithms", "9780262046305", 2, "Computer Science", "MIT Press", 2022, 3, 1312, 8500.0 },
                { "Modern Operating Systems", "9780133591620", 3, "Computer Science", "Pearson", 2014, 3, 1136, 6200.0 },
                { "Computer Networks", "9780132126953", 3, "Computer Science", "Pearson", 2010, 4, 960, 5800.0 },
                { "The Art of Computer Programming", "9780201896831", 4, "Computer Science", "Addison-Wesley", 1997, 2, 650, 7400.0 },
                { "The C++ Programming Language", "9780321563842", 5, "Computer Science", "Addison-Wesley", 2013, 3, 1368, 5400.0 },
                { "Things Fall Apart", "9780385474542", 6, "Fiction", "Anchor Books", 1994, 3, 209, 750.0 },
                { "The God of Small Things", "9780679457312", 7, "Fiction", "Random House", 1997, 4, 340, 650.0 },
                { "Malgudi Days", "9780143039655", 8, "Fiction", "Penguin", 2006, 5, 264, 399.0 },
                { "The Guide", "9780143039648", 8, "Fiction", "Penguin", 2006, 3, 220, 350.0 },
                { "1984", "9780451524935", 9, "Fiction", "Signet Classic", 1950, 6, 328, 450.0 },
                { "Animal Farm", "9780452284241", 9, "Fiction", "Signet", 2003, 4, 144, 320.0 },
                { "Sapiens", "9780062316097", 10, "History", "Harper", 2015, 5, 464, 899.0 },
                { "Homo Deus", "9780062464316", 10, "History", "Harper", 2017, 3, 464, 950.0 },
                { "Surely You're Joking, Mr. Feynman!", "9780393316049", 11, "Science", "W. W. Norton", 1997, 4, 350, 780.0 },
                { "The Feynman Lectures on Physics", "9780465023820", 11, "Science", "Basic Books", 2011, 2, 1552, 9200.0 },
                { "A Brief History of Time", "9780553380163", 12, "Science", "Bantam", 1998, 5, 212, 599.0 },
                { "The Universe in a Nutshell", "9780553802023", 12, "Science", "Bantam", 2001, 2, 224, 890.0 },
                { "The Innovator's Dilemma", "9781633691780", 13, "Business", "Harvard Business Review", 2016, 3, 288, 1450.0 },
                { "Thinking, Fast and Slow", "9780374533557", 14, "Business", "Farrar, Straus and Giroux", 2013, 4, 499, 999.0 },
                { "Wings of Fire", "9788173711466", 15, "History", "Universities Press", 1999, 6, 180, 275.0 },
                { "Ignited Minds", "9780143424123", 15, "History", "Penguin", 2015, 4, 208, 250.0 },
                { "Oxford English Dictionary", "9780199571123", 9, "Reference", "Oxford University Press", 2011, 2, 1728, 4200.0 },
                { "Data Structures Handbook", "9780262033848", 2, "Reference", "MIT Press", 2009, 2, 1180, 5100.0 },
        };

        for (Object[] d : data) {
            Book b = new Book((String) d[1], (String) d[0]);
            b.addAuthorId(authorList.get((Integer) d[2]).getId());
            String genreName = (String) d[3];
            genreList.stream().filter(g -> g.getName().equals(genreName)).findFirst()
                    .ifPresent(g -> b.setGenreId(g.getId()));
            b.setPublisher((String) d[4]);
            b.setPublicationDate(LocalDate.of((Integer) d[5], 1, 1));
            b.setTotalCopies((Integer) d[6]);
            b.setAvailableCopies((Integer) d[6]);
            b.setPageCount((Integer) d[7]);
            b.setPrice((Double) d[8]);
            b.setLanguage("English");
            b.setReferenceOnly("Reference".equals(genreName));
            b.setShelfLocation(shelf(genreName));
            b.setTags(List.of(genreName.toLowerCase().replace(' ', '-')));
            b.setAddedOn(Dates.today().minusDays(30 + random.nextInt(400)));
            books.save(b);
        }
    }

    private String shelf(String genre) {
        return switch (genre) {
            case "Computer Science" -> "CS-" + (10 + random.nextInt(40));
            case "Fiction" -> "FIC-" + (10 + random.nextInt(40));
            case "Science" -> "SCI-" + (10 + random.nextInt(30));
            case "History" -> "HIS-" + (10 + random.nextInt(20));
            case "Business" -> "BUS-" + (10 + random.nextInt(20));
            default -> "REF-" + (1 + random.nextInt(9));
        };
    }

    private List<Member> seedMembers() {
        // first, last, email, type, role
        Object[][] data = {
                { "Aditi", "Sharma", "admin@library.edu", MemberType.STAFF, Role.ADMIN },
                { "Rahul", "Verma", "librarian@library.edu", MemberType.STAFF, Role.LIBRARIAN },
                { "Meera", "Nair", "meera.nair@library.edu", MemberType.FACULTY, Role.MEMBER },
                { "Pranav", "Menon", "pranav.menon@student.edu", MemberType.STUDENT, Role.MEMBER },
                { "Sneha", "Iyer", "sneha.iyer@student.edu", MemberType.STUDENT, Role.MEMBER },
                { "Karthik", "Raju", "karthik.raju@student.edu", MemberType.STUDENT, Role.MEMBER },
                { "Divya", "Pillai", "divya.pillai@student.edu", MemberType.STUDENT, Role.MEMBER },
                { "Arjun", "Das", "arjun.das@student.edu", MemberType.STUDENT, Role.MEMBER },
                { "Nithya", "Balan", "nithya.balan@library.edu", MemberType.FACULTY, Role.MEMBER },
                { "Vikram", "Sethi", "vikram.sethi@library.edu", MemberType.STAFF, Role.MEMBER },
                { "Fatima", "Khan", "fatima.khan@student.edu", MemberType.STUDENT, Role.MEMBER },
                { "Joseph", "Thomas", "joseph.thomas@guest.edu", MemberType.VISITOR, Role.MEMBER },
        };
        String hash = PasswordHasher.hash(DEFAULT_PASSWORD);
        List<Member> list = new ArrayList<>();
        for (Object[] d : data) {
            Member m = new Member(members.nextId(), (String) d[0], (String) d[1], (MemberType) d[3]);
            m.setEmail((String) d[2]);
            m.setRole((Role) d[4]);
            m.setPhone("+91 98" + (400000 + random.nextInt(99999)));
            m.setAddress("Block " + (char) ('A' + random.nextInt(6)) + ", Campus Residency, Kurnool");
            m.setDateOfBirth(LocalDate.of(1975 + random.nextInt(30), 1 + random.nextInt(12), 1 + random.nextInt(28)));
            m.setRegisteredOn(Dates.today().minusDays(60 + random.nextInt(500)));
            m.setMembershipExpiry(Dates.today().plusDays(random.nextInt(400) - 20));
            m.setPasswordHash(hash);
            members.save(m);
            list.add(m);
        }
        return list;
    }

    /**
     * Creates six months of circulation history plus a handful of live loans,
     * overdue items, reservations and fines so every screen has real content.
     */
    private void seedLoans(List<Member> memberList) {
        List<Book> catalogue = books.findWhere(b -> !b.isReferenceOnly());
        List<Member> borrowers = memberList.stream().filter(m -> m.getRole() == Role.MEMBER).toList();

        // Closed loans spread over the last six months.
        for (int i = 0; i < 70; i++) {
            Book book = catalogue.get(random.nextInt(catalogue.size()));
            Member member = borrowers.get(random.nextInt(borrowers.size()));
            LocalDate issued = Dates.today().minusDays(20 + random.nextInt(170));
            LocalDate due = issued.plusDays(member.getType().loanDays());
            LocalDate returned = due.minusDays(random.nextInt(8) - 3);
            if (returned.isAfter(Dates.today())) returned = Dates.today().minusDays(1);
            if (returned.isBefore(issued)) returned = issued.plusDays(1);

            Loan loan = new Loan(loans.nextId(), book.getIsbn(), member.getId(), issued, due);
            loan.setReturnDate(returned);
            loan.setIssuedBy("MB-0002");
            loan.setReturnedTo("MB-0002");
            long late = Math.max(0, Dates.daysBetween(due, returned) - member.getType().graceDays());
            if (late > 0) {
                double fine = Math.min(late * member.getType().finePerDay(), book.getPrice());
                loan.setFine(Math.round(fine * 100) / 100.0);
                loan.setFinePaid(loan.getFine());
                Payment p = new Payment(payments.nextId(), member.getId(), loan.getId(), loan.getFine());
                p.setCollectedBy("MB-0002");
                p.setPaidAt(returned.atTime(11, 30));
                payments.save(p);
            }
            loan.setStatus(LoanStatus.RETURNED);
            loans.save(loan);
        }

        // Live loans, a few of them already overdue.
        for (int i = 0; i < 14; i++) {
            Book book = catalogue.get(random.nextInt(catalogue.size()));
            if (book.getAvailableCopies() <= 0) continue;
            Member member = borrowers.get(random.nextInt(borrowers.size()));
            boolean overdue = i < 5;
            LocalDate issued = overdue
                    ? Dates.today().minusDays(member.getType().loanDays() + 3 + random.nextInt(14))
                    : Dates.today().minusDays(random.nextInt(member.getType().loanDays()));
            LocalDate due = issued.plusDays(member.getType().loanDays());

            Loan loan = new Loan(loans.nextId(), book.getIsbn(), member.getId(), issued, due);
            loan.setIssuedBy("MB-0002");
            long late = Math.max(0, Dates.daysBetween(due, Dates.today()) - member.getType().graceDays());
            if (late > 0) {
                double fine = Math.min(late * member.getType().finePerDay(), book.getPrice());
                loan.setFine(Math.round(fine * 100) / 100.0);
                loan.setStatus(LoanStatus.OVERDUE);
                member.addFine(loan.getFine());
                members.save(member);
                Notification alert = new Notification(notifications.nextId(), member.getId(),
                        NotificationType.OVERDUE, "Loan overdue by " + late + " days",
                        "Loan " + loan.getId() + " was due on " + Dates.format(due) + ".");
                alert.setReference("OVERDUE:" + loan.getId() + ":" + Dates.today());
                notifications.save(alert);
            }
            book.checkOut();
            books.save(book);
            loans.save(loan);
        }

        // Exhaust one popular title completely and queue reservations behind it.
        Book popular = books.findById("9780451524935").orElse(catalogue.get(0));
        while (popular.getAvailableCopies() > 0) {
            Member member = borrowers.get(random.nextInt(borrowers.size()));
            boolean holds = loans.findOpenByMember(member.getId()).stream()
                    .anyMatch(l -> l.getIsbn().equals(popular.getIsbn()));
            if (holds) { popular.checkOut(); continue; }
            LocalDate issued = Dates.today().minusDays(random.nextInt(10));
            Loan loan = new Loan(loans.nextId(), popular.getIsbn(), member.getId(), issued,
                    issued.plusDays(member.getType().loanDays()));
            loan.setIssuedBy("MB-0002");
            popular.checkOut();
            loans.save(loan);
        }
        books.save(popular);

        int position = 1;
        for (Member member : borrowers) {
            if (position > 3) break;
            boolean holds = loans.findOpenByMember(member.getId()).stream()
                    .anyMatch(l -> l.getIsbn().equals(popular.getIsbn()));
            if (holds) continue;
            Reservation r = new Reservation(reservations.nextId(), popular.getIsbn(), member.getId(), position);
            r.setPlacedAt(Dates.now().minusDays(position));
            reservations.save(r);
            position++;
        }
    }
}
