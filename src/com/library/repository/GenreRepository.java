package com.library.repository;

import com.library.model.Genre;

import java.util.Comparator;
import java.util.List;

public class GenreRepository extends Repository<Genre> {

    private static final String[] COLUMNS = { "id", "name", "description" };

    public GenreRepository(DataStore store) { super(store, "genres"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return "GN"; }

    @Override protected String idOf(Genre g) { return g.getId(); }

    @Override protected Row toRow(Genre g) {
        return new Row().put("id", g.getId()).put("name", g.getName()).put("description", g.getDescription());
    }

    @Override protected Genre fromRow(Row r) {
        return new Genre(r.str("id"), r.str("name"), r.str("description"));
    }

    public List<Genre> sorted() {
        return findSorted(g -> true, Comparator.comparing(Genre::getName));
    }

    public String nameOf(String id) {
        return findById(id).map(Genre::getName).orElse("Uncategorised");
    }
}
