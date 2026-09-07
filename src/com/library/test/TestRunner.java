package com.library.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * A tiny assertion harness. The project deliberately has no external
 * dependencies, so the test suite ships with its own runner.
 */
public class TestRunner {

    private final List<String> failures = new ArrayList<>();
    private int passed;
    private String suite = "";

    public void suite(String name) {
        suite = name;
        System.out.println("\n  " + name);
        System.out.println("  " + "-".repeat(66));
    }

    public void check(String description, BooleanSupplier condition) {
        boolean ok;
        try {
            ok = condition.getAsBoolean();
        } catch (Throwable t) {
            ok = false;
            description += "  (threw " + t.getClass().getSimpleName() + ": " + t.getMessage() + ")";
        }
        if (ok) {
            passed++;
            System.out.printf("    PASS  %s%n", description);
        } else {
            failures.add(suite + " \u2192 " + description);
            System.out.printf("    FAIL  %s%n", description);
        }
    }

    public void equals(String description, Object expected, Object actual) {
        check(description + "  [expected " + expected + ", got " + actual + "]",
                () -> expected == null ? actual == null : expected.equals(actual));
    }

    /** Asserts that the block throws, which is how the circulation rules are tested. */
    public void throwsError(String description, Runnable block) {
        boolean threw = false;
        try {
            block.run();
        } catch (Exception e) {
            threw = true;
        }
        boolean result = threw;
        check(description, () -> result);
    }

    public int report() {
        System.out.println("\n  " + "=".repeat(66));
        System.out.printf("  %d passed, %d failed%n", passed, failures.size());
        failures.forEach(f -> System.out.println("    \u2717 " + f));
        System.out.println("  " + "=".repeat(66) + "\n");
        return failures.isEmpty() ? 0 : 1;
    }
}
