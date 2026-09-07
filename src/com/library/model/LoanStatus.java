package com.library.model;

/** Lifecycle states of a loan record. */
public enum LoanStatus {
    ACTIVE("Active"),
    RETURNED("Returned"),
    OVERDUE("Overdue"),
    LOST("Lost"),
    DAMAGED("Damaged");

    private final String label;

    LoanStatus(String label) { this.label = label; }

    public String label() { return label; }

    public boolean isOpen() { return this == ACTIVE || this == OVERDUE; }

    public static LoanStatus of(String name) {
        for (LoanStatus s : values()) if (s.name().equalsIgnoreCase(name)) return s;
        return ACTIVE;
    }
}
