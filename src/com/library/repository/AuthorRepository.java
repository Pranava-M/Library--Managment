package com.library.repository;

import com.library.model.Author;

import java.util.Comparator;
import java.util.List;

public class AuthorRepository extends Repository<Author> {

    private static final String[] COLUMNS = { "id", "firstName", "lastName", "dateOfBirth", "nationality", "biography" };

    public AuthorRepository(DataStore store) { super(store, "authors"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return "AU-TH"; }

    @Override protected String idOf(Author a) { return a.getId(); }

    @Override protected Row toRow(Author a) {
        return new Row()
                .put("id", a.getId())
                .put("firstName", a.getFirstName())
                .put("lastName", a.getLastName())
                .put("dateOfBirth", a.getDateOfBirth())
                .put("nationality", a.getNationality())
                .put("biography", a.getBiography());
    }

    @Override protected Author fromRow(Row r) {
        Author a = new Author(r.str("id"), r.str("firstName"), r.str("lastName"));
        a.setDateOfBirth(r.date("dateOfBirth"));
        a.setNationality(r.str("nationality"));
        a.setBiography(r.str("biography"));
        return a;
    }

    public List<Author> sorted() {
        return findSorted(a -> true, Comparator.comparing(Author::getFullName));
    }

    public String nameOf(String id) {
        return findById(id).map(Author::getFullName).orElse("Unknown");
    }
}
