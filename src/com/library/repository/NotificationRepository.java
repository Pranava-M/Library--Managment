package com.library.repository;

import com.library.model.Notification;
import com.library.model.NotificationType;

import java.util.Comparator;
import java.util.List;

public class NotificationRepository extends Repository<Notification> {

    private static final String[] COLUMNS = {
            "id", "memberId", "type", "title", "message", "createdAt", "read", "reference"
    };

    public NotificationRepository(DataStore store) { super(store, "notifications"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return "NT"; }

    @Override protected int idWidth() { return 6; }

    @Override protected String idOf(Notification n) { return n.getId(); }

    @Override protected Row toRow(Notification n) {
        return new Row()
                .put("id", n.getId())
                .put("memberId", n.getMemberId())
                .put("type", n.getType())
                .put("title", n.getTitle())
                .put("message", n.getMessage())
                .put("createdAt", n.getCreatedAt())
                .put("read", n.isRead())
                .put("reference", n.getReference());
    }

    @Override protected Notification fromRow(Row r) {
        Notification n = new Notification();
        n.setId(r.str("id"));
        n.setMemberId(r.str("memberId"));
        n.setType(NotificationType.of(r.str("type")));
        n.setTitle(r.str("title"));
        n.setMessage(r.str("message"));
        n.setCreatedAt(r.dateTime("createdAt"));
        n.setRead(r.b("read"));
        n.setReference(r.str("reference"));
        return n;
    }

    public List<Notification> latest(int limit) {
        return stream()
                .sorted(Comparator.comparing(Notification::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .toList();
    }

    public List<Notification> forMember(String memberId) {
        return stream()
                .filter(n -> memberId.equals(n.getMemberId()))
                .sorted(Comparator.comparing(Notification::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public long unreadCount() { return count(n -> !n.isRead()); }

    /** Prevents the scheduler from raising the same alert twice for the same loan. */
    public boolean alreadySent(NotificationType type, String reference) {
        return findFirst(n -> n.getType() == type && reference.equals(n.getReference())).isPresent();
    }
}
