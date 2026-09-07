package com.library.model;

/** Lifecycle states of a hold placed on a title with no free copy. */
public enum ReservationStatus {
    WAITING("Waiting"),
    READY("Ready for pickup"),
    FULFILLED("Fulfilled"),
    CANCELLED("Cancelled"),
    EXPIRED("Expired");

    private final String label;

    ReservationStatus(String label) { this.label = label; }

    public String label() { return label; }

    public static ReservationStatus of(String name) {
        for (ReservationStatus s : values()) if (s.name().equalsIgnoreCase(name)) return s;
        return WAITING;
    }
}
