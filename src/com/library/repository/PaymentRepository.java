package com.library.repository;

import com.library.model.Payment;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class PaymentRepository extends Repository<Payment> {

    private static final String[] COLUMNS = {
            "id", "memberId", "loanId", "amount", "method", "waiver", "paidAt", "collectedBy", "remarks"
    };

    public PaymentRepository(DataStore store) { super(store, "payments"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return "PY"; }

    @Override protected int idWidth() { return 5; }

    @Override protected String idOf(Payment p) { return p.getId(); }

    @Override protected Row toRow(Payment p) {
        return new Row()
                .put("id", p.getId())
                .put("memberId", p.getMemberId())
                .put("loanId", p.getLoanId())
                .put("amount", p.getAmount())
                .put("method", p.getMethod())
                .put("waiver", p.isWaiver())
                .put("paidAt", p.getPaidAt())
                .put("collectedBy", p.getCollectedBy())
                .put("remarks", p.getRemarks());
    }

    @Override protected Payment fromRow(Row r) {
        Payment p = new Payment();
        p.setId(r.str("id"));
        p.setMemberId(r.str("memberId"));
        p.setLoanId(r.str("loanId"));
        p.setAmount(r.d("amount"));
        p.setMethod(r.str("method", "CASH"));
        p.setWaiver(r.b("waiver"));
        p.setPaidAt(r.dateTime("paidAt"));
        p.setCollectedBy(r.str("collectedBy"));
        p.setRemarks(r.str("remarks"));
        return p;
    }

    public List<Payment> recent(int limit) {
        return stream()
                .sorted(Comparator.comparing(Payment::getPaidAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .toList();
    }

    public List<Payment> findByMember(String memberId) {
        return findWhere(p -> p.getMemberId().equals(memberId));
    }

    public double collectedSince(LocalDate from) {
        return stream()
                .filter(p -> !p.isWaiver() && p.getPaidAt() != null && !p.getPaidAt().toLocalDate().isBefore(from))
                .mapToDouble(Payment::getAmount)
                .sum();
    }

    public double totalCollected() {
        return stream().filter(p -> !p.isWaiver()).mapToDouble(Payment::getAmount).sum();
    }

    public double totalWaived() {
        return stream().filter(Payment::isWaiver).mapToDouble(Payment::getAmount).sum();
    }
}
