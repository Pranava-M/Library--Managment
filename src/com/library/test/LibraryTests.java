package com.library.test;

import com.library.AppContext;
import com.library.model.*;
import com.library.security.PasswordHasher;
import com.library.service.SearchQuery;
import com.library.service.SeedService;
import com.library.util.Dates;
import com.library.util.Money;
import com.library.util.Validators;

/**
 * End to end checks over a throwaway data directory. Run with:
 *   java -cp out com.library.test.LibraryTests
 */
public class LibraryTests {

    public static void main(String[] args) {
        TestRunner t = new TestRunner();
        AppContext ctx = AppContext.initialise("data-test");

        SeedService seeder = new SeedService(ctx.books(), ctx.authors(), ctx.genres(), ctx.members(),
                ctx.loans(), ctx.reservations(), ctx.payments(), ctx.notifications(), ctx.auditEntries());
        seeder.wipe();
        seeder.seed();

        validation(t);
        security(t);
        catalogue(t, ctx);
        circulation(t, ctx);
        reservations(t, ctx);
        fines(t, ctx);
        reporting(t, ctx);

        ctx.shutdown();
        System.exit(t.report());
    }

    private static void validation(TestRunner t) {
        t.suite("Validation");
        t.check("valid ISBN-13 accepted", () -> Validators.isValidIsbn("9780132350884"));
        t.check("valid ISBN-10 accepted", () -> Validators.isValidIsbn("0306406152"));
        t.check("bad check digit rejected", () -> !Validators.isValidIsbn("9780132350885"));
        t.check("short number rejected", () -> !Validators.isValidIsbn("12345"));
        t.throwsError("blank email rejected", () -> Validators.requireEmail(""));
        t.throwsError("malformed email rejected", () -> Validators.requireEmail("not-an-email"));
        t.equals("money rounds to two places", 12.35, Money.round(12.3456));
    }

    private static void security(TestRunner t) {
        t.suite("Password hashing");
        String hash = PasswordHasher.hash("library123");
        t.check("correct password verifies", () -> PasswordHasher.verify("library123", hash));
        t.check("wrong password rejected", () -> !PasswordHasher.verify("library124", hash));
        t.check("salt makes hashes unique",
                () -> !PasswordHasher.hash("library123").equals(PasswordHasher.hash("library123")));
        t.check("strength meter rates a weak password low", () -> PasswordHasher.strength("abc") <= 1);
        t.check("strength meter rates a strong password high", () -> PasswordHasher.strength("Str0ng!Passw0rd") >= 3);
    }

    private static void catalogue(TestRunner t, AppContext ctx) {
        t.suite("Catalogue and search");
        t.check("demo catalogue loaded", () -> ctx.books().count() > 20);
        t.check("title search finds Clean Code",
                () -> ctx.catalog().search(new SearchQuery().setText("clean code")).items().stream()
                        .anyMatch(b -> b.getTitle().equals("Clean Code")));
        t.check("ISBN search is exact",
                () -> ctx.catalog().search(new SearchQuery().setText("9780451524935")).totalItems() >= 1);
        t.check("author search works",
                () -> ctx.catalog().search(new SearchQuery().setText("orwell")).totalItems() >= 2);
        t.check("available filter excludes fully issued titles",
                () -> ctx.catalog().search(new SearchQuery().setAvailableOnly(true)).items().stream()
                        .allMatch(Book::isAvailable));
        t.check("paging splits the result set",
                () -> ctx.catalog().search(new SearchQuery().setPageSize(5)).items().size() == 5);
        t.throwsError("duplicate ISBN rejected",
                () -> ctx.catalog().addBook(new Book("9780451524935", "Duplicate"), "test"));
    }

    private static void circulation(TestRunner t, AppContext ctx) {
        t.suite("Circulation rules");
        Member student = ctx.members().findFirst(m -> m.getType() == MemberType.STUDENT
                && m.getOutstandingFine() == 0).orElseThrow();
        Book free = ctx.books().findFirst(b -> b.getAvailableCopies() > 0 && !b.isReferenceOnly()
                && ctx.loans().findOpenByMember(student.getId()).stream()
                        .noneMatch(l -> l.getIsbn().equals(b.getIsbn()))).orElseThrow();

        int before = free.getAvailableCopies();
        Loan loan = ctx.circulation().issue(student.getId(), free.getIsbn(), "test");
        t.equals("a copy leaves the shelf on issue", before - 1,
                ctx.books().findById(free.getIsbn()).orElseThrow().getAvailableCopies());
        t.equals("due date follows the member category",
                Dates.today().plusDays(student.getType().loanDays()), loan.getDueDate());
        t.throwsError("the same title cannot be issued twice to one member",
                () -> ctx.circulation().issue(student.getId(), free.getIsbn(), "test"));

        Book reference = ctx.books().findFirst(Book::isReferenceOnly).orElseThrow();
        t.throwsError("reference titles cannot be borrowed",
                () -> ctx.circulation().issue(student.getId(), reference.getIsbn(), "test"));

        Loan renewed = ctx.circulation().renew(loan.getId(), "test");
        t.equals("renewal extends the due date and counts", 1, renewed.getRenewals());

        ctx.circulation().returnBook(loan.getId(), "test", LoanStatus.RETURNED);
        t.equals("the copy comes back on return", before,
                ctx.books().findById(free.getIsbn()).orElseThrow().getAvailableCopies());
        t.throwsError("a closed loan cannot be returned again",
                () -> ctx.circulation().returnBook(loan.getId(), "test", LoanStatus.RETURNED));

        Member limited = ctx.members().findFirst(m -> m.getType() == MemberType.VISITOR).orElseThrow();
        t.check("the borrowing limit is enforced", () -> {
            try {
                for (int i = 0; i < limited.getMaxBooks() + 2; i++) {
                    Book b = ctx.books().findAvailable().get(i);
                    ctx.circulation().issue(limited.getId(), b.getIsbn(), "test");
                }
                return false;
            } catch (Exception e) {
                return true;
            }
        });
    }

    private static void reservations(TestRunner t, AppContext ctx) {
        t.suite("Reservations");
        Book exhausted = ctx.books().findFirst(b -> b.getAvailableCopies() == 0 && !b.isReferenceOnly()).orElse(null);
        if (exhausted == null) {
            t.check("a fully issued title exists in the demo data", () -> false);
            return;
        }
        t.check("a waiting queue exists", () -> !ctx.reservations().queueFor(exhausted.getIsbn()).isEmpty());
        t.check("queue positions start at one",
                () -> ctx.reservations().queueFor(exhausted.getIsbn()).get(0).getQueuePosition() == 1);

        Member waiting = ctx.members().findById(
                ctx.reservations().queueFor(exhausted.getIsbn()).get(0).getMemberId()).orElseThrow();
        t.throwsError("the same member cannot reserve twice",
                () -> ctx.circulation().reserve(waiting.getId(), exhausted.getIsbn(), "test"));

        Book available = ctx.books().findAvailable().get(0);
        t.throwsError("a title on the shelf cannot be reserved",
                () -> ctx.circulation().reserve(waiting.getId(), available.getIsbn(), "test"));

        Loan open = ctx.loans().findByBook(exhausted.getIsbn()).stream().filter(Loan::isOpen).findFirst().orElseThrow();
        ctx.circulation().returnBook(open.getId(), "test", LoanStatus.RETURNED);
        t.check("returning promotes the head of the queue",
                () -> ctx.reservations().queueFor(exhausted.getIsbn()).stream()
                        .anyMatch(r -> r.getStatus() == ReservationStatus.READY));
    }

    private static void fines(TestRunner t, AppContext ctx) {
        t.suite("Fines");
        Member debtor = ctx.members().findWithFines().stream().findFirst().orElse(null);
        if (debtor == null) {
            t.check("the demo data produced at least one fine", () -> false);
            return;
        }
        double owed = debtor.getOutstandingFine();
        t.check("a fine was raised", () -> owed > 0);
        t.throwsError("overpayment is rejected",
                () -> ctx.circulation().payFine(debtor.getId(), null, owed + 100, "CASH", "test"));

        ctx.circulation().payFine(debtor.getId(), null, owed / 2, "CASH", "test");
        t.check("a part payment reduces the balance",
                () -> ctx.members().findById(debtor.getId()).orElseThrow().getOutstandingFine() < owed);

        double remaining = ctx.members().findById(debtor.getId()).orElseThrow().getOutstandingFine();
        ctx.circulation().waiveFine(debtor.getId(), remaining, "test waiver", "test");
        t.equals("a waiver clears the rest", 0.0,
                ctx.members().findById(debtor.getId()).orElseThrow().getOutstandingFine());
        t.check("receipts were written", () -> ctx.payments().count() > 0);
    }

    private static void reporting(TestRunner t, AppContext ctx) {
        t.suite("Reporting and persistence");
        var k = ctx.reports().kpis();
        t.check("KPIs count titles", () -> k.titles() > 0);
        t.check("copies never exceed the total", () -> k.availableCopies() <= k.totalCopies());
        t.equals("the trend covers six months", 6, ctx.reports().circulationTrend(6).size());
        t.check("genre distribution is populated", () -> !ctx.reports().genreDistribution().isEmpty());
        t.check("utilisation is a percentage",
                () -> ctx.reports().utilisationRate() >= 0 && ctx.reports().utilisationRate() <= 100);
        t.check("the audit trail recorded the test activity", () -> ctx.audit().count() > 0);

        AppContext reloaded = AppContext.initialise("data-test");
        t.equals("data survives a restart", ctx.books().count(), reloaded.books().count());
    }
}
