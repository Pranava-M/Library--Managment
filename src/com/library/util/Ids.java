package com.library.util;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Generates readable sequential identifiers such as BK-0007 or LN-000042. */
public final class Ids {

    private static final Map<String, AtomicInteger> COUNTERS = new HashMap<>();

    private Ids() { }

    /** Primes a counter from identifiers already present in storage. */
    public static synchronized void prime(String prefix, Collection<String> existing) {
        int max = 0;
        for (String id : existing) {
            if (id == null || !id.startsWith(prefix + "-")) continue;
            try {
                max = Math.max(max, Integer.parseInt(id.substring(prefix.length() + 1)));
            } catch (NumberFormatException ignored) { }
        }
        COUNTERS.put(prefix, new AtomicInteger(max));
    }

    public static synchronized String next(String prefix, int width) {
        AtomicInteger c = COUNTERS.computeIfAbsent(prefix, k -> new AtomicInteger(0));
        return prefix + "-" + String.format("%0" + width + "d", c.incrementAndGet());
    }
}
