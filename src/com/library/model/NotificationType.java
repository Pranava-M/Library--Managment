package com.library.model;

/** Categories used by the notification centre. */
public enum NotificationType {
    DUE_SOON("Due soon"),
    OVERDUE("Overdue"),
    RESERVATION_READY("Reservation ready"),
    FINE("Fine"),
    MEMBERSHIP("Membership"),
    SYSTEM("System");

    private final String label;

    NotificationType(String label) { this.label = label; }

    public String label() { return label; }

    public static NotificationType of(String name) {
        for (NotificationType t : values()) if (t.name().equalsIgnoreCase(name)) return t;
        return SYSTEM;
    }
}
