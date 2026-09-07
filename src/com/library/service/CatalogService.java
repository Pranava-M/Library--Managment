package com.library.service;

import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.model.*;
import com.library.repository.*;
import com.library.util.Dates;
import com.library.util.Validators;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything to do with titles, authors, genres and searching the collection. */
public class CatalogService {

    private final BookRepository books;
    private final AuthorRepository authors;
    private final GenreRepository genres;
    private final LoanRepository loans;
    private final AuditService audit;

    public CatalogService(BookRepository books, AuthorRepository authors, GenreRepository genres,
                          LoanRepository loans, AuditService audit) {
        this.books = books;
        this.authors = authors;
        this.genres = genres;
        this.loans = loans;
        this.audit = audit;
    }

    // ------------------------------------------------------------------ books

    public List<Book> allBooks() { return books.findAll(); }

    public Book getBook(String isbn) {
        return books.findById(isbn).orElseThrow(() -> new NotFoundException("Book", isbn));
    }

    public Book addBook(Book book, String actorId) {
        book.setIsbn(Validators.requireIsbn(book.getIsbn()));
        Validators.requireText(book.getTitle(), "Title");
        if (books.exists(book.getIsbn())) {
            throw new BusinessRuleException("A book with ISBN " + book.getIsbn() + " is already catalogued.");
        }
        if (book.getTotalCopies() < 1) book.setTotalCopies(1);
        book.setAvailableCopies(book.getTotalCopies());
        book.setAddedOn(Dates.today());
        books.save(book);
        audit.record(actorId, "CREATE", "Book", book.getIsbn(), "Added \"" + book.getTitle() + "\"");
        return book;
    }

    public Book updateBook(Book book, String actorId) {
        Book existing = getBook(book.getIsbn());
        int issued = existing.getIssuedCopies();
        if (book.getTotalCopies() < issued) {
            throw new BusinessRuleException("Total copies cannot drop below " + issued
                    + " because that many are currently on loan.");
        }
        book.setAvailableCopies(book.getTotalCopies() - issued);
        book.setAddedOn(existing.getAddedOn());
        books.save(book);
        audit.record(actorId, "UPDATE", "Book", book.getIsbn(), "Updated \"" + book.getTitle() + "\"");
        return book;
    }

    public void deleteBook(String isbn, String actorId) {
        Book book = getBook(isbn);
        boolean onLoan = loans.findByBook(isbn).stream().anyMatch(Loan::isOpen);
        if (onLoan) {
            throw new BusinessRuleException("\"" + book.getTitle()
                    + "\" cannot be removed while copies are still on loan.");
        }
        books.delete(isbn);
        audit.record(actorId, "DELETE", "Book", isbn, "Removed \"" + book.getTitle() + "\"");
    }

    // ---------------------------------------------------------------- lookups

    public List<Author> allAuthors() { return authors.sorted(); }

    public List<Genre> allGenres() { return genres.sorted(); }

    public Author addAuthor(String firstName, String lastName, String nationality, String actorId) {
        Author a = new Author(authors.nextId(), Validators.requireText(firstName, "First name"),
                Validators.requireText(lastName, "Last name"));
        a.setNationality(nationality);
        authors.save(a);
        audit.record(actorId, "CREATE", "Author", a.getId(), a.getFullName());
        return a;
    }

    public Genre addGenre(String name, String description, String actorId) {
        Genre g = new Genre(genres.nextId(), Validators.requireText(name, "Genre name"), description);
        genres.save(g);
        audit.record(actorId, "CREATE", "Genre", g.getId(), g.getName());
        return g;
    }

    public String authorNames(Book book) {
        if (book.getAuthorIds().isEmpty()) return "Unknown";
        List<String> names = new ArrayList<>();
        for (String id : book.getAuthorIds()) names.add(authors.nameOf(id));
        return String.join(", ", names);
    }

    public String genreName(Book book) { return genres.nameOf(book.getGenreId()); }

    public List<String> allLanguages() {
        return books.stream().map(Book::getLanguage).filter(l -> l != null && !l.isBlank())
                .distinct().sorted().toList();
    }

    // ----------------------------------------------------------------- search

    /**
     * Multi-field search with filters, sorting and paging. Free text is scored
     * so an exact title match outranks a publisher that merely contains the word.
     */
    public PageResult<Book> search(SearchQuery q) {
        Map<Book, Integer> scored = new LinkedHashMap<>();
        String text = q.getText().toLowerCase();

        for (Book b : books.findAll()) {
            if (!q.getGenreId().isEmpty() && !q.getGenreId().equals(b.getGenreId())) continue;
            if (!q.getAuthorId().isEmpty() && !b.getAuthorIds().contains(q.getAuthorId())) continue;
            if (!q.getLanguage().isEmpty() && !q.getLanguage().equalsIgnoreCase(b.getLanguage())) continue;
            if (q.isAvailableOnly() && !b.isAvailable()) continue;
            if (!q.isIncludeReference() && b.isReferenceOnly()) continue;
            if (q.getYearFrom() > 0 && b.getPublicationYear() < q.getYearFrom()) continue;
            if (q.getYearTo() > 0 && b.getPublicationYear() > q.getYearTo()) continue;

            int score = text.isEmpty() ? 1 : score(b, text);
            if (score > 0) scored.put(b, score);
        }

        List<Book> matches = new ArrayList<>(scored.keySet());
        matches.sort(comparatorFor(q.getSort(), scored));

        int total = matches.size();
        int from = Math.min((q.getPage() - 1) * q.getPageSize(), total);
        int to = Math.min(from + q.getPageSize(), total);
        return new PageResult<>(new ArrayList<>(matches.subList(from, to)), q.getPage(), q.getPageSize(), total);
    }

    private int score(Book b, String text) {
        int score = 0;
        String title = safe(b.getTitle());
        if (title.equals(text)) score += 100;
        else if (title.startsWith(text)) score += 60;
        else if (title.contains(text)) score += 40;

        if (safe(b.getSubtitle()).contains(text)) score += 15;
        if (safe(b.getIsbn()).contains(text)) score += 80;
        if (safe(authorNames(b)).contains(text)) score += 30;
        if (safe(genreName(b)).contains(text)) score += 12;
        if (safe(b.getPublisher()).contains(text)) score += 8;
        if (safe(b.getDescription()).contains(text)) score += 4;
        for (String tag : b.getTags()) if (safe(tag).contains(text)) score += 10;
        return score;
    }

    private String safe(String s) { return s == null ? "" : s.toLowerCase(); }

    private Comparator<Book> comparatorFor(SearchQuery.Sort sort, Map<Book, Integer> scored) {
        return switch (sort) {
            case TITLE -> Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
            case NEWEST -> Comparator.comparingInt(Book::getPublicationYear).reversed()
                    .thenComparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
            case POPULARITY -> Comparator.comparingLong((Book b) -> loans.findByBook(b.getIsbn()).size()).reversed()
                    .thenComparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
            case AVAILABILITY -> Comparator.comparingInt(Book::getAvailableCopies).reversed()
                    .thenComparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
            case RELEVANCE -> Comparator.comparingInt((Book b) -> scored.getOrDefault(b, 0)).reversed()
                    .thenComparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
        };
    }

    /** Titles borrowed by readers who also borrowed this one, used on the detail view. */
    public List<Book> recommendations(String isbn, int limit) {
        List<String> readers = loans.findByBook(isbn).stream().map(Loan::getMemberId).distinct().toList();
        Map<String, Integer> tally = new LinkedHashMap<>();
        for (String memberId : readers) {
            for (Loan l : loans.findByMember(memberId)) {
                if (l.getIsbn().equals(isbn)) continue;
                tally.merge(l.getIsbn(), 1, Integer::sum);
            }
        }
        return tally.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(e -> books.findById(e.getKey()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .toList();
    }
}
