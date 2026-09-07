package com.library.repository;

import com.library.model.Reservation;
import com.library.model.ReservationStatus;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class ReservationRepository extends Repository<Reservation> {

    private static final String[] COLUMNS = {
            "id", "isbn", "memberId", "placedAt", "status", "queuePosition",
            "readyOn", "expiresOn", "notes"
    };

    public ReservationRepository(DataStore store) { super(store, "reservations"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return "RS"; }

    @Override protected String idOf(Reservation r) { return r.getId(); }

    @Override protected Row toRow(Reservation v) {
        return new Row()
                .put("id", v.getId())
                .put("isbn", v.getIsbn())
                .put("memberId", v.getMemberId())
                .put("placedAt", v.getPlacedAt())
                .put("status", v.getStatus())
                .put("queuePosition", v.getQueuePosition())
                .put("readyOn", v.getReadyOn())
                .put("expiresOn", v.getExpiresOn())
                .put("notes", v.getNotes());
    }

    @Override protected Reservation fromRow(Row r) {
        Reservation v = new Reservation();
        v.setId(r.str("id"));
        v.setIsbn(r.str("isbn"));
        v.setMemberId(r.str("memberId"));
        v.setPlacedAt(r.dateTime("placedAt"));
        v.setStatus(ReservationStatus.of(r.str("status")));
        v.setQueuePosition(r.i("queuePosition"));
        v.setReadyOn(r.date("readyOn"));
        v.setExpiresOn(r.date("expiresOn"));
        v.setNotes(r.str("notes"));
        return v;
    }

    /** The waiting queue for a title, ordered by the position assigned when placed. */
    public List<Reservation> queueFor(String isbn) {
        return findSorted(v -> v.getIsbn().equals(isbn) && v.isPending(),
                Comparator.comparingInt(Reservation::getQueuePosition));
    }

    public Optional<Reservation> nextInQueue(String isbn) {
        return queueFor(isbn).stream().filter(v -> v.getStatus() == ReservationStatus.WAITING).findFirst();
    }

    public List<Reservation> findPending() {
        return findSorted(Reservation::isPending, Comparator.comparingInt(Reservation::getQueuePosition));
    }

    public List<Reservation> findByMember(String memberId) {
        return findWhere(v -> v.getMemberId().equals(memberId));
    }

    public boolean hasPending(String isbn, String memberId) {
        return findFirst(v -> v.getIsbn().equals(isbn) && v.getMemberId().equals(memberId) && v.isPending()).isPresent();
    }
}
