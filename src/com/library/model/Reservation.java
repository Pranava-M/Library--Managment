package com.library.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A hold placed on a title whose copies are all on loan. */
public class Reservation {

    private String id;
    private String isbn;
    private String memberId;
    private LocalDateTime placedAt = LocalDateTime.now();
    private ReservationStatus status = ReservationStatus.WAITING;
    private int queuePosition;
    private LocalDate readyOn;
    private LocalDate expiresOn;
    private String notes = "";

    public Reservation() { }

    public Reservation(String id, String isbn, String memberId, int queuePosition) {
        this.id = id;
        this.isbn = isbn;
        this.memberId = memberId;
        this.queuePosition = queuePosition;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public LocalDateTime getPlacedAt() { return placedAt; }
    public void setPlacedAt(LocalDateTime placedAt) { this.placedAt = placedAt; }

    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }

    public int getQueuePosition() { return queuePosition; }
    public void setQueuePosition(int queuePosition) { this.queuePosition = queuePosition; }

    public LocalDate getReadyOn() { return readyOn; }
    public void setReadyOn(LocalDate readyOn) { this.readyOn = readyOn; }

    public LocalDate getExpiresOn() { return expiresOn; }
    public void setExpiresOn(LocalDate expiresOn) { this.expiresOn = expiresOn; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes == null ? "" : notes; }

    public boolean isPending() {
        return status == ReservationStatus.WAITING || status == ReservationStatus.READY;
    }

    @Override public String toString() { return id + " / " + isbn + " / " + memberId; }
}
