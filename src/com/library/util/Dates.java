package com.library.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/** Central place for every date calculation and format used by the system. */
public final class Dates {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy");

    private Dates() { }

    public static LocalDate today() { return LocalDate.now(); }

    public static LocalDateTime now() { return LocalDateTime.now(); }

    public static String format(LocalDate d) { return d == null ? "-" : d.format(DATE); }

    public static String format(LocalDateTime d) { return d == null ? "-" : d.format(DATE_TIME); }

    public static String monthLabel(LocalDate d) { return d.format(MONTH); }

    public static long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to);
    }

    /** Positive number of days a due date has been exceeded, or 0 if not overdue. */
    public static long daysOverdue(LocalDate dueDate, LocalDate reference) {
        return Math.max(0, daysBetween(dueDate, reference));
    }

    public static boolean isPast(LocalDate d) { return d != null && d.isBefore(today()); }

    /** Human friendly relative wording used across the UI. */
    public static String relative(LocalDate d) {
        if (d == null) return "-";
        long days = daysBetween(today(), d);
        if (days == 0) return "today";
        if (days == 1) return "tomorrow";
        if (days == -1) return "yesterday";
        if (days > 0) return "in " + days + " days";
        return Math.abs(days) + " days ago";
    }
}
