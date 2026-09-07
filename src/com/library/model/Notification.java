package com.library.model;

import java.time.LocalDateTime;

/** An entry in the notification centre, addressed to a member or to all staff. */
public class Notification {

    private String id;
    private String memberId;
    private NotificationType type = NotificationType.SYSTEM;
    private String title;
    private String message;
    private LocalDateTime createdAt = LocalDateTime.now();
    private boolean read;
    private String reference = "";

    public Notification() { }

    public Notification(String id, String memberId, NotificationType type, String title, String message) {
        this.id = id;
        this.memberId = memberId;
        this.type = type;
        this.title = title;
        this.message = message;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public NotificationType getType() { return type; }
    public void setType(NotificationType type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference == null ? "" : reference; }
}
