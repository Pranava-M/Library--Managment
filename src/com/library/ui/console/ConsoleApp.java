package com.library.ui.console;

import com.library.AppContext;
import com.library.exception.LibraryException;
import com.library.model.*;
import com.library.service.SearchQuery;
import com.library.util.Dates;
import com.library.util.Money;

import java.util.List;
import java.util.Scanner;

/**
 * A full text interface over the same services as the graphical desk. Useful on
 * a headless machine and for demonstrating that the UI layers are interchangeable.
 */
public class ConsoleApp {

    private static final String LINE = "-".repeat(78);

    private final AppContext ctx;
    private final Scanner in = new Scanner(System.in);

    public ConsoleApp(AppContext ctx) { this.ctx = ctx; }

    public void run() {
        banner();
        if (!signIn()) return;
        ctx.startup();
        mainMenu();
        ctx.shutdown();
        System.out.println("\nGoodbye.");
    }

    private void banner() {
        System.out.println("\n" + LINE);
        System.out.println("  ATHENAEUM  \u00b7  Library Management System  \u00b7  console interface");
        System.out.println(LINE);
    }

    private boolean signIn() {
        for (int attempt = 0; attempt < 3; attempt++) {
            System.out.print("\nEmail    : ");
            String email = in.nextLine().trim();
            System.out.print("Password : ");
            String password = in.nextLine().trim();
            try {
                Session s = ctx.auth().login(email, password);
                System.out.println("\nWelcome, " + s.getMember().getFullName() + " (" + s.getRole().label() + ")");
                return true;
            } catch (LibraryException e) {
                System.out.println("  " + e.getMessage());
            }
        }
        System.out.println("\nToo many failed attempts.");
        return false;
    }

    private void mainMenu() {
        while (true) {
            System.out.println("\n" + LINE);
            System.out.println("  1 Dashboard        4 Circulation      7 Reports");
            System.out.println("  2 Catalogue        5 Reservations     8 Notifications");
            System.out.println("  3 Members          6 Fines            0 Sign out");
            System.out.println(LINE);
            switch (prompt("Choose")) {
                case "1" -> dashboard();
                case "2" -> catalogueMenu();
                case "3" -> membersMenu();
                case "4" -> circulationMenu();
                case "5" -> reservationsMenu();
                case "6" -> finesMenu();
                case "7" -> reports();
                case "8" -> notifications();
                case "0" -> { ctx.auth().logout(); return; }
                default -> System.out.println("  Unknown option.");
            }
        }
    }

    // ------------------------------------------------------------- dashboard

    private void dashboard() {
        ctx.circulation().refreshOverdueState();
        var k = ctx.reports().kpis();
        System.out.println("\n  DASHBOARD  \u00b7  " + Dates.format(Dates.today()));
        System.out.println(LINE);
        System.out.printf("  Titles %-6d Copies %-6d On shelf %-6d Members %-6d%n",
                k.titles(), k.totalCopies(), k.availableCopies(), k.members());
        System.out.printf("  On loan %-5d Overdue %-5d Holds %-8d Fines due %s%n",
                k.openLoans(), k.overdueLoans(), k.reservations(), Money.format(k.outstandingFines()));
        System.out.println(LINE);
        System.out.println("  Most borrowed:");
        ctx.reports().topBooks(5).forEach(m ->
                System.out.printf("    %-32s %.0f loans%n", m.label(), m.value()));
    }

    // ------------------------------------------------------------- catalogue

    private void catalogueMenu() {
        while (true) {
            System.out.println("\n  CATALOGUE   1 Search   2 List available   3 Add book   0 Back");
            switch (prompt("Choose")) {
                case "1" -> searchBooks();
                case "2" -> printBooks(ctx.books().findAvailable());
                case "3" -> addBook();
                case "0" -> { return; }
                default -> System.out.println("  Unknown option.");
            }
        }
    }

    private void searchBooks() {
        String text = prompt("Search text");
        var result = ctx.catalog().search(new SearchQuery().setText(text).setPageSize(20));
        System.out.println("  " + result.totalItems() + " match(es)");
        printBooks(result.items());
    }

    private void printBooks(List<Book> books) {
        System.out.println("\n  " + LINE);
        System.out.printf("  %-15s %-34s %-16s %-8s%n", "ISBN", "TITLE", "AUTHOR", "COPIES");
        System.out.println("  " + LINE);
        for (Book b : books) {
            System.out.printf("  %-15s %-34s %-16s %d/%d%n",
                    b.getIsbn(), trim(b.getTitle(), 33), trim(ctx.catalog().authorNames(b), 15),
                    b.getAvailableCopies(), b.getTotalCopies());
        }
    }

    private void addBook() {
        try {
            Book b = new Book(prompt("ISBN"), prompt("Title"));
            b.setPublisher(prompt("Publisher"));
            b.setTotalCopies(Integer.parseInt(prompt("Copies")));
            ctx.catalog().addBook(b, actor());
            System.out.println("  Added.");
        } catch (Exception e) {
            System.out.println("  " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- members

    private void membersMenu() {
        while (true) {
            System.out.println("\n  MEMBERS   1 List   2 With fines   3 Member card   0 Back");
            switch (prompt("Choose")) {
                case "1" -> printMembers(ctx.memberService().allMembers());
                case "2" -> printMembers(ctx.members().findWithFines());
                case "3" -> memberCard();
                case "0" -> { return; }
                default -> System.out.println("  Unknown option.");
            }
        }
    }

    private void printMembers(List<Member> members) {
        System.out.println("\n  " + LINE);
        System.out.printf("  %-9s %-22s %-9s %-7s %-10s%n", "ID", "NAME", "CATEGORY", "BOOKS", "FINE");
        System.out.println("  " + LINE);
        for (Member m : members) {
            System.out.printf("  %-9s %-22s %-9s %-7s %-10s%n",
                    m.getId(), trim(m.getFullName(), 21), m.getType().label(),
                    ctx.memberService().borrowingSummary(m), Money.format(m.getOutstandingFine()));
        }
    }

    private void memberCard() {
        String id = prompt("Member id").toUpperCase();
        ctx.members().findById(id).ifPresentOrElse(m -> {
            System.out.println("\n  " + m.getFullName() + "  \u00b7  " + m.getType().label()
                    + "  \u00b7  expires " + Dates.format(m.getMembershipExpiry()));
            System.out.println("  Outstanding fine: " + Money.format(m.getOutstandingFine()));
            System.out.println("  Loan history:");
            for (Loan l : ctx.loans().findByMember(m.getId())) {
                System.out.printf("    %-10s %-30s %-11s %s%n", l.getId(),
                        trim(ctx.books().findById(l.getIsbn()).map(Book::getTitle).orElse("-"), 29),
                        l.getStatus().label(), Dates.format(l.getDueDate()));
            }
        }, () -> System.out.println("  No such member."));
    }

    // ------------------------------------------------------------ circulation

    private void circulationMenu() {
        while (true) {
            System.out.println("\n  CIRCULATION   1 Issue   2 Return   3 Renew   4 Open loans   5 Overdue   0 Back");
            switch (prompt("Choose")) {
                case "1" -> issue();
                case "2" -> returnBook();
                case "3" -> renew();
                case "4" -> printLoans(ctx.circulation().openLoans());
                case "5" -> printLoans(ctx.circulation().overdueLoans());
                case "0" -> { return; }
                default -> System.out.println("  Unknown option.");
            }
        }
    }

    private void issue() {
        try {
            Loan l = ctx.circulation().issue(prompt("Member id").toUpperCase(), prompt("ISBN"), actor());
            System.out.println("  Issued " + l.getId() + ", due " + Dates.format(l.getDueDate()));
        } catch (LibraryException e) {
            System.out.println("  " + e.getMessage());
        }
    }

    private void returnBook() {
        try {
            Loan l = ctx.circulation().returnBook(prompt("Loan id").toUpperCase(), actor(), LoanStatus.RETURNED);
            System.out.println(l.getFine() > 0
                    ? "  Returned with a fine of " + Money.format(l.getFine())
                    : "  Returned, no fine.");
        } catch (LibraryException e) {
            System.out.println("  " + e.getMessage());
        }
    }

    private void renew() {
        try {
            Loan l = ctx.circulation().renew(prompt("Loan id").toUpperCase(), actor());
            System.out.println("  Renewed until " + Dates.format(l.getDueDate()));
        } catch (LibraryException e) {
            System.out.println("  " + e.getMessage());
        }
    }

    private void printLoans(List<Loan> loans) {
        System.out.println("\n  " + LINE);
        System.out.printf("  %-10s %-28s %-18s %-12s %-9s%n", "LOAN", "TITLE", "MEMBER", "DUE", "STATUS");
        System.out.println("  " + LINE);
        for (Loan l : loans) {
            System.out.printf("  %-10s %-28s %-18s %-12s %-9s%n", l.getId(),
                    trim(ctx.books().findById(l.getIsbn()).map(Book::getTitle).orElse("-"), 27),
                    trim(ctx.members().findById(l.getMemberId()).map(Member::getFullName).orElse("-"), 17),
                    Dates.format(l.getDueDate()), l.getStatus().label());
        }
    }

    // ----------------------------------------------------------- reservations

    private void reservationsMenu() {
        while (true) {
            System.out.println("\n  RESERVATIONS   1 Pending   2 Place   3 Cancel   0 Back");
            switch (prompt("Choose")) {
                case "1" -> {
                    for (Reservation r : ctx.reservations().findPending()) {
                        System.out.printf("  %-8s %-28s %-18s #%d  %s%n", r.getId(),
                                trim(ctx.books().findById(r.getIsbn()).map(Book::getTitle).orElse("-"), 27),
                                trim(ctx.members().findById(r.getMemberId()).map(Member::getFullName).orElse("-"), 17),
                                r.getQueuePosition(), r.getStatus().label());
                    }
                }
                case "2" -> {
                    try {
                        Reservation r = ctx.circulation().reserve(prompt("Member id").toUpperCase(), prompt("ISBN"), actor());
                        System.out.println("  Placed at position " + r.getQueuePosition());
                    } catch (LibraryException e) {
                        System.out.println("  " + e.getMessage());
                    }
                }
                case "3" -> {
                    try {
                        ctx.circulation().cancelReservation(prompt("Reservation id").toUpperCase(), actor());
                        System.out.println("  Cancelled.");
                    } catch (LibraryException e) {
                        System.out.println("  " + e.getMessage());
                    }
                }
                case "0" -> { return; }
                default -> System.out.println("  Unknown option.");
            }
        }
    }

    // ------------------------------------------------------------------ fines

    private void finesMenu() {
        ctx.circulation().refreshOverdueState();
        System.out.println("\n  MEMBERS OWING MONEY");
        for (Member m : ctx.members().findWithFines()) {
            System.out.printf("    %-9s %-24s %s%n", m.getId(), trim(m.getFullName(), 23),
                    Money.format(m.getOutstandingFine()));
        }
        if (prompt("Collect a payment? (y/n)").equalsIgnoreCase("y")) {
            try {
                String id = prompt("Member id").toUpperCase();
                double amount = Double.parseDouble(prompt("Amount"));
                ctx.circulation().payFine(id, null, amount, "CASH", actor());
                System.out.println("  Receipt issued.");
            } catch (Exception e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // ---------------------------------------------------------------- reports

    private void reports() {
        var r = ctx.reports();
        System.out.println("\n  REPORTS");
        System.out.println(LINE);
        System.out.printf("  Stock utilisation %.0f%%   On-time returns %.0f%%   Average loan %.1f days%n",
                r.utilisationRate(), r.onTimeReturnRate(), r.averageLoanDurationDays());
        System.out.println("\n  Issues per month:");
        r.circulationTrend(6).forEach(m -> System.out.printf("    %-10s %s%n", m.label(), bar(m.value())));
        System.out.println("\n  Collection by genre:");
        r.genreDistribution().forEach(m -> System.out.printf("    %-18s %s%n", m.label(), bar(m.value())));
    }

    private String bar(double value) {
        return "\u2588".repeat(Math.max(1, (int) Math.round(value))) + "  " + (long) value;
    }

    private void notifications() {
        ctx.notifier().runChecks();
        System.out.println("\n  NOTIFICATIONS");
        for (Notification n : ctx.notifier().latest(15)) {
            System.out.printf("  [%s] %-34s %s%n", n.getType().label(), trim(n.getTitle(), 33),
                    Dates.format(n.getCreatedAt()));
        }
    }

    // ----------------------------------------------------------------- helper

    private String prompt(String label) {
        System.out.print("  " + label + ": ");
        return in.nextLine().trim();
    }

    private String actor() { return ctx.auth().current().getMember().getId(); }

    private static String trim(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "\u2026";
    }
}
