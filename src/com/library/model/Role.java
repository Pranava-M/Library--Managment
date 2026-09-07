package com.library.model;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/** Application roles and the permissions granted to each of them. */
public enum Role {

    ADMIN("Administrator", EnumSet.allOf(Permission.class)),

    LIBRARIAN("Librarian", EnumSet.of(
            Permission.VIEW_CATALOGUE, Permission.MANAGE_BOOKS, Permission.VIEW_MEMBERS,
            Permission.MANAGE_MEMBERS, Permission.ISSUE_LOAN, Permission.RETURN_LOAN,
            Permission.RENEW_LOAN, Permission.MANAGE_RESERVATIONS, Permission.COLLECT_FINE,
            Permission.VIEW_REPORTS, Permission.EXPORT_DATA)),

    MEMBER("Member", EnumSet.of(
            Permission.VIEW_CATALOGUE, Permission.VIEW_OWN_ACTIVITY, Permission.PLACE_RESERVATION));

    private final String label;
    private final Set<Permission> permissions;

    Role(String label, Set<Permission> permissions) {
        this.label = label;
        this.permissions = permissions;
    }

    public String label() { return label; }

    public Set<Permission> permissions() { return permissions; }

    public boolean can(Permission p) { return permissions.contains(p); }

    public static Role of(String name) {
        return Arrays.stream(values())
                .filter(r -> r.name().equalsIgnoreCase(name))
                .findFirst()
                .orElse(MEMBER);
    }
}
