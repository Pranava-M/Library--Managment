package com.library.service;

import com.library.exception.LibraryException;
import com.library.model.*;
import com.library.repository.*;
import com.library.util.Dates;
import com.library.util.Money;
import com.library.util.Validators;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** CSV import of a catalogue file and CSV export of any on-screen report. */
public class ImportExportService {

    /** How an import went: what was accepted and why anything was rejected. */
    public record ImportReport(int imported, int skipped, List<String> problems) { }

    private final BookRepository books;
    private final MemberRepository members;
    private final LoanRepository loans;
    private final CatalogService catalog;
    private final AuditService audit;

    public ImportExportService(BookRepository books, MemberRepository members, LoanRepository loans,
                               CatalogService catalog, AuditService audit) {
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.catalog = catalog;
        this.audit = audit;
    }

    /** Expected header: isbn,title,author,genre,publisher,year,copies,language,pages,price */
    public ImportReport importBooks(Path file, String actorId) {
        List<String> problems = new ArrayList<>();
        int imported = 0, skipped = 0;
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new LibraryException("Could not read " + file, e);
        }
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) continue;
            List<String> f = Csv.parse(line);
            try {
                String isbn = Validators.requireIsbn(get(f, 0));
                if (books.exists(isbn)) throw new IllegalStateException("already catalogued");
                Book b = new Book(isbn, Validators.requireText(get(f, 1), "Title"));
                String authorName = get(f, 2);
                if (!authorName.isBlank()) {
                    String[] parts = authorName.trim().split("\\s+", 2);
                    Author author = catalog.allAuthors().stream()
                            .filter(a -> a.getFullName().equalsIgnoreCase(authorName.trim()))
                            .findFirst()
                            .orElseGet(() -> catalog.addAuthor(parts[0], parts.length > 1 ? parts[1] : "", "", actorId));
                    b.addAuthorId(author.getId());
                }
                String genreName = get(f, 3);
                if (!genreName.isBlank()) {
                    Genre genre = catalog.allGenres().stream()
                            .filter(g -> g.getName().equalsIgnoreCase(genreName.trim()))
                            .findFirst()
                            .orElseGet(() -> catalog.addGenre(genreName.trim(), "Imported", actorId));
                    b.setGenreId(genre.getId());
                }
                b.setPublisher(get(f, 4));
                String year = get(f, 5);
                if (!year.isBlank()) b.setPublicationDate(java.time.LocalDate.of(Integer.parseInt(year.trim()), 1, 1));
                b.setTotalCopies(Math.max(1, parseInt(get(f, 6), 1)));
                b.setLanguage(get(f, 7).isBlank() ? "English" : get(f, 7));
                b.setPageCount(parseInt(get(f, 8), 0));
                b.setPrice(parseDouble(get(f, 9), 0));
                catalog.addBook(b, actorId);
                imported++;
            } catch (Exception e) {
                skipped++;
                problems.add("Line " + (i + 1) + ": " + e.getMessage());
            }
        }
        audit.record(actorId, "IMPORT", "Book", "-", imported + " imported, " + skipped + " skipped");
        return new ImportReport(imported, skipped, problems);
    }

    public Path exportBooks(Path file) {
        List<String> lines = new ArrayList<>();
        lines.add("ISBN,Title,Authors,Genre,Publisher,Year,Total copies,Available,Language,Pages,Price");
        for (Book b : books.findAll()) {
            lines.add(Csv.line(b.getIsbn(), b.getTitle(), catalog.authorNames(b), catalog.genreName(b),
                    b.getPublisher(), String.valueOf(b.getPublicationYear()), String.valueOf(b.getTotalCopies()),
                    String.valueOf(b.getAvailableCopies()), b.getLanguage(), String.valueOf(b.getPageCount()),
                    Money.plain(b.getPrice())));
        }
        return write(file, lines);
    }

    public Path exportMembers(Path file) {
        List<String> lines = new ArrayList<>();
        lines.add("ID,Name,Email,Phone,Category,Role,Registered,Expires,Active,Outstanding fine");
        for (Member m : members.findAll()) {
            lines.add(Csv.line(m.getId(), m.getFullName(), m.getEmail(), m.getPhone(), m.getType().label(),
                    m.getRole().label(), Dates.format(m.getRegisteredOn()), Dates.format(m.getMembershipExpiry()),
                    String.valueOf(m.isActive()), Money.plain(m.getOutstandingFine())));
        }
        return write(file, lines);
    }

    public Path exportLoans(Path file) {
        List<String> lines = new ArrayList<>();
        lines.add("Loan ID,ISBN,Title,Member,Issued,Due,Returned,Status,Renewals,Fine,Paid");
        for (Loan l : loans.findAll()) {
            String title = books.findById(l.getIsbn()).map(Book::getTitle).orElse("-");
            String member = members.findById(l.getMemberId()).map(Member::getFullName).orElse(l.getMemberId());
            lines.add(Csv.line(l.getId(), l.getIsbn(), title, member, Dates.format(l.getIssueDate()),
                    Dates.format(l.getDueDate()), Dates.format(l.getReturnDate()), l.getStatus().label(),
                    String.valueOf(l.getRenewals()), Money.plain(l.getFine()), Money.plain(l.getFinePaid())));
        }
        return write(file, lines);
    }

    /** Generic export used by the reports page for any table it displays. */
    public Path exportTable(Path file, List<String> header, List<List<String>> rows) {
        List<String> lines = new ArrayList<>();
        lines.add(Csv.line(header.toArray(new String[0])));
        for (List<String> row : rows) lines.add(Csv.line(row.toArray(new String[0])));
        return write(file, lines);
    }

    private Path write(Path file, List<String> lines) {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new LibraryException("Could not write " + file, e);
        }
    }

    private static String get(List<String> f, int i) { return i < f.size() ? f.get(i).trim() : ""; }

    private static int parseInt(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fallback; }
    }

    private static double parseDouble(String s, double fallback) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return fallback; }
    }

    /** Thin adapter so this service does not depend on the repository package internals. */
    private static final class Csv {
        static List<String> parse(String line) { return com.library.repository.Csv.parseLine(line); }
        static String line(String... values) {
            List<String> safe = new ArrayList<>(values.length);
            for (String v : values) safe.add(v == null ? "" : v);
            return com.library.repository.Csv.encodeLine(safe);
        }
    }
}
