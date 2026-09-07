package com.library.util;

import java.text.DecimalFormat;

/** Small helper so currency is rounded and rendered the same way everywhere. */
public final class Money {

    public static final String SYMBOL = "\u20B9";

    private Money() { }

    public static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static String format(double value) {
        return SYMBOL + new DecimalFormat("#,##0.00").format(round(value));
    }

    public static String plain(double value) {
        return new DecimalFormat("#,##0.00").format(round(value));
    }
}
