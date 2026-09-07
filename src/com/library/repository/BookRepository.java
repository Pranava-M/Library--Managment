package com.library.repository;

import com.library.model.Book;

import java.util.Comparator;
import java.util.List;

public class BookRepository extends Repository<Book> {

    private static final String[] COLUMNS = {
            "isbn", "title", "subtitle", "authorIds", "genreId", "publicationDate",
            "totalCopies", "availableCopies", "publisher", "edition", "description",
            "language", "pageCount", "referenceOnly", "shelfLocation", "price", "tags", "addedOn"
    };

    public BookRepository(DataStore store) { super(store, "books"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return null; }

    @Override protected String idOf(Book b) { return b.getIsbn(); }

    @Override protected Row toRow(Book b) {
        return new Row()
                .put("isbn", b.getIsbn())
                .put("title", b.getTitle())
                .put("subtitle", b.getSubtitle())
                .putList("authorIds", b.getAuthorIds())
                .put("genreId", b.getGenreId())
                .put("publicationDate", b.getPublicationDate())
                .put("totalCopies", b.getTotalCopies())
                .put("availableCopies", b.getAvailableCopies())
                .put("publisher", b.getPublisher())
                .put("edition", b.getEdition())
                .put("description", b.getDescription())
                .put("language", b.getLanguage())
                .put("pageCount", b.getPageCount())
                .put("referenceOnly", b.isReferenceOnly())
                .put("shelfLocation", b.getShelfLocation())
                .put("price", b.getPrice())
                .putList("tags", b.getTags())
                .put("addedOn", b.getAddedOn());
    }

    @Override protected Book fromRow(Row r) {
        Book b = new Book(r.str("isbn"), r.str("title"));
        b.setSubtitle(r.str("subtitle"));
        b.setAuthorIds(r.list("authorIds"));
        b.setGenreId(r.str("genreId"));
        b.setPublicationDate(r.date("publicationDate"));
        b.setTotalCopies(r.i("totalCopies"));
        b.setAvailableCopies(r.i("availableCopies"));
        b.setPublisher(r.str("publisher"));
        b.setEdition(r.i("edition"));
        b.setDescription(r.str("description"));
        b.setLanguage(r.str("language", "English"));
        b.setPageCount(r.i("pageCount"));
        b.setReferenceOnly(r.b("referenceOnly"));
        b.setShelfLocation(r.str("shelfLocation"));
        b.setPrice(r.d("price"));
        b.setTags(r.list("tags"));
        if (r.date("addedOn") != null) b.setAddedOn(r.date("addedOn"));
        return b;
    }

    public List<Book> findAvailable() {
        return findSorted(Book::isAvailable, Comparator.comparing(Book::getTitle));
    }

    public List<Book> findByGenre(String genreId) {
        return findWhere(b -> genreId.equals(b.getGenreId()));
    }

    public List<Book> findByAuthor(String authorId) {
        return findWhere(b -> b.getAuthorIds().contains(authorId));
    }

    public int totalCopies() { return stream().mapToInt(Book::getTotalCopies).sum(); }

    public int availableCopies() { return stream().mapToInt(Book::getAvailableCopies).sum(); }
}
