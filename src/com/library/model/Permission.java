package com.library.model;

/** Fine grained actions guarded by the access control layer. */
public enum Permission {
    VIEW_CATALOGUE("browse the catalogue"),
    MANAGE_BOOKS("add or edit books"),
    VIEW_MEMBERS("view members"),
    MANAGE_MEMBERS("add or edit members"),
    ISSUE_LOAN("issue a book"),
    RETURN_LOAN("return a book"),
    RENEW_LOAN("renew a loan"),
    MANAGE_RESERVATIONS("manage reservations"),
    PLACE_RESERVATION("place a reservation"),
    COLLECT_FINE("collect a fine"),
    WAIVE_FINE("waive a fine"),
    VIEW_REPORTS("view reports"),
    VIEW_AUDIT("view the audit trail"),
    EXPORT_DATA("export data"),
    MANAGE_SETTINGS("change system settings"),
    VIEW_OWN_ACTIVITY("view personal activity");

    private final String description;

    Permission(String description) { this.description = description; }

    public String description() { return description; }
}
