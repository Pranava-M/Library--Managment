package com.library.repository;

import com.library.util.Dates;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A named bag of string values representing one stored record. Mapping happens
 * by column name rather than position, so adding a column never corrupts old files.
 */
public class Row {

    private static final String LIST_SEPARATOR = ";";

    private final Map<String, String> values = new LinkedHashMap<>();

    public Row put(String key, String value) {
        values.put(key, value == null ? "" : value);
        return this;
    }

    public Row put(String key, int value) { return put(key, String.valueOf(value)); }

    public Row put(String key, double value) { return put(key, String.valueOf(value)); }

    public Row put(String key, boolean value) { return put(key, String.valueOf(value)); }

    public Row put(String key, Enum<?> value) { return put(key, value == null ? "" : value.name()); }

    public Row put(String key, LocalDate value) {
        return put(key, value == null ? "" : value.format(Dates.ISO_DATE));
    }

    public Row put(String key, LocalDateTime value) {
        return put(key, value == null ? "" : value.toString());
    }

    public Row putList(String key, List<String> value) {
        return put(key, value == null ? "" : String.join(LIST_SEPARATOR, value));
    }

    public String str(String key) {
        String v = values.get(key);
        return v == null ? "" : v;
    }

    public String str(String key, String fallback) {
        String v = str(key);
        return v.isEmpty() ? fallback : v;
    }

    public int i(String key) {
        try { return Integer.parseInt(str(key)); } catch (Exception e) { return 0; }
    }

    public double d(String key) {
        try { return Double.parseDouble(str(key)); } catch (Exception e) { return 0d; }
    }

    public boolean b(String key) { return Boolean.parseBoolean(str(key)); }

    public LocalDate date(String key) {
        String v = str(key);
        try { return v.isEmpty() ? null : LocalDate.parse(v, Dates.ISO_DATE); } catch (Exception e) { return null; }
    }

    public LocalDateTime dateTime(String key) {
        String v = str(key);
        try { return v.isEmpty() ? null : LocalDateTime.parse(v); } catch (Exception e) { return null; }
    }

    public List<String> list(String key) {
        String v = str(key);
        if (v.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(v.split(LIST_SEPARATOR)));
    }

    public List<String> orderedValues(String[] columns) {
        List<String> out = new ArrayList<>(columns.length);
        for (String c : columns) out.add(str(c));
        return out;
    }

    public static Row of(String[] columns, List<String> raw) {
        Row row = new Row();
        for (int i = 0; i < columns.length; i++) {
            row.put(columns[i], i < raw.size() ? raw.get(i) : "");
        }
        return row;
    }

    @Override public String toString() { return values.toString(); }
}
