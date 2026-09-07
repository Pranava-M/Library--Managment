package com.library.repository;

import com.library.util.Ids;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Generic in-memory repository with write-through persistence. Subclasses only
 * describe how one entity maps to and from a stored row.
 */
public abstract class Repository<T> {

    protected final DataStore store;
    protected final String table;
    protected final Map<String, T> cache = new LinkedHashMap<>();

    protected Repository(DataStore store, String table) {
        this.store = store;
        this.table = table;
    }

    protected abstract String[] columns();

    protected abstract Row toRow(T entity);

    protected abstract T fromRow(Row row);

    protected abstract String idOf(T entity);

    /** Identifier prefix, for example "BK". Return null for entities with natural keys. */
    protected abstract String idPrefix();

    protected int idWidth() { return 4; }

    public void load() {
        cache.clear();
        for (Row row : store.read(table, columns())) {
            T entity = fromRow(row);
            cache.put(idOf(entity), entity);
        }
        if (idPrefix() != null) Ids.prime(idPrefix(), cache.keySet());
    }

    public String nextId() {
        return Ids.next(idPrefix(), idWidth());
    }

    protected void flush() {
        List<Row> rows = new ArrayList<>(cache.size());
        for (T e : cache.values()) rows.add(toRow(e));
        store.write(table, columns(), rows);
    }

    public T save(T entity) {
        cache.put(idOf(entity), entity);
        flush();
        return entity;
    }

    public void saveAll(Collection<T> entities) {
        for (T e : entities) cache.put(idOf(e), e);
        flush();
    }

    public boolean delete(String id) {
        boolean removed = cache.remove(id) != null;
        if (removed) flush();
        return removed;
    }

    public Optional<T> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(cache.get(id));
    }

    public boolean exists(String id) { return id != null && cache.containsKey(id); }

    public List<T> findAll() { return new ArrayList<>(cache.values()); }

    public List<T> findWhere(Predicate<T> predicate) {
        return cache.values().stream().filter(predicate).toList();
    }

    public Optional<T> findFirst(Predicate<T> predicate) {
        return cache.values().stream().filter(predicate).findFirst();
    }

    public List<T> findSorted(Predicate<T> predicate, Comparator<T> comparator) {
        return cache.values().stream().filter(predicate).sorted(comparator).toList();
    }

    public Stream<T> stream() { return cache.values().stream(); }

    public long count() { return cache.size(); }

    public long count(Predicate<T> predicate) { return cache.values().stream().filter(predicate).count(); }

    public void clear() {
        cache.clear();
        flush();
    }
}
