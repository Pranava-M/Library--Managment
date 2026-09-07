package com.library.model;

/**
 * Membership categories. Every borrowing privilege in the system is derived
 * from this enum, so changing a policy means changing one line here.
 */
public enum MemberType {

    STUDENT("Student", 5, 14, 2.00, 2, 1),
    FACULTY("Faculty", 10, 30, 1.00, 3, 3),
    STAFF("Staff", 7, 21, 1.50, 2, 2),
    VISITOR("Visitor", 2, 7, 5.00, 0, 0);

    private final String label;
    private final int maxBooks;
    private final int loanDays;
    private final double finePerDay;
    private final int maxRenewals;
    private final int graceDays;

    MemberType(String label, int maxBooks, int loanDays, double finePerDay, int maxRenewals, int graceDays) {
        this.label = label;
        this.maxBooks = maxBooks;
        this.loanDays = loanDays;
        this.finePerDay = finePerDay;
        this.maxRenewals = maxRenewals;
        this.graceDays = graceDays;
    }

    public String label() { return label; }
    public int maxBooks() { return maxBooks; }
    public int loanDays() { return loanDays; }
    public double finePerDay() { return finePerDay; }
    public int maxRenewals() { return maxRenewals; }
    public int graceDays() { return graceDays; }

    public static MemberType of(String name) {
        for (MemberType t : values()) if (t.name().equalsIgnoreCase(name)) return t;
        return STUDENT;
    }
}
