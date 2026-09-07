package com.library.util;

import com.library.exception.ValidationException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Field level validation shared by the console UI, the Swing UI and the services. */
public final class Validators {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[\\w.-]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[+]?[0-9 \\-]{7,15}$");

    private Validators() { }

    public static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new ValidationException(field + " is required.");
        return value.trim();
    }

    public static String requireEmail(String value) {
        String v = requireText(value, "Email");
        if (!EMAIL.matcher(v).matches()) throw new ValidationException("\"" + v + "\" is not a valid email address.");
        return v.toLowerCase();
    }

    public static String requirePhone(String value) {
        String v = requireText(value, "Phone number");
        if (!PHONE.matcher(v).matches()) throw new ValidationException("\"" + v + "\" is not a valid phone number.");
        return v;
    }

    public static int requireCount(String value, String field) {
        int n;
        try {
            n = Integer.parseInt(value.trim());
        } catch (Exception e) {
            throw new ValidationException(field + " must be a whole number.");
        }
        if (n < 0) throw new ValidationException(field + " cannot be negative.");
        return n;
    }

    public static double requireAmount(String value, String field) {
        double n;
        try {
            n = Double.parseDouble(value.trim());
        } catch (Exception e) {
            throw new ValidationException(field + " must be a number.");
        }
        if (n <= 0) throw new ValidationException(field + " must be greater than zero.");
        return n;
    }

    public static LocalDate requireDate(String value, String field) {
        try {
            return LocalDate.parse(value.trim(), Dates.ISO_DATE);
        } catch (Exception e) {
            throw new ValidationException(field + " must be in yyyy-MM-dd format.");
        }
    }

    /**
     * Validates an ISBN-10 or ISBN-13 including its check digit, which is what
     * separates a real catalogue from one that accepts any string.
     */
    public static String requireIsbn(String value) {
        String raw = requireText(value, "ISBN").replaceAll("[\\s-]", "");
        if (isValidIsbn(raw)) return raw;
        throw new ValidationException("\"" + value + "\" is not a valid ISBN-10 or ISBN-13 (check digit failed).");
    }

    public static boolean isValidIsbn(String raw) {
        if (raw == null) return false;
        String v = raw.replaceAll("[\\s-]", "");
        return (v.length() == 10 && isbn10Valid(v)) || (v.length() == 13 && isbn13Valid(v));
    }

    private static boolean isbn10Valid(String s) {
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char c = s.charAt(i);
            int digit;
            if (Character.isDigit(c)) digit = c - '0';
            else if (i == 9 && (c == 'X' || c == 'x')) digit = 10;
            else return false;
            sum += digit * (10 - i);
        }
        return sum % 11 == 0;
    }

    private static boolean isbn13Valid(String s) {
        int sum = 0;
        for (int i = 0; i < 13; i++) {
            char c = s.charAt(i);
            if (!Character.isDigit(c)) return false;
            sum += (c - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return sum % 10 == 0;
    }
}
