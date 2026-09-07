package com.library.repository;

import com.library.model.Loan;
import com.library.model.LoanStatus;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class LoanRepository extends Repository<Loan> {

    private static final String[] COLUMNS = {
            "id", "isbn", "memberId", "issueDate", "dueDate", "returnDate", "status",
            "renewals", "fine", "finePaid", "issuedBy", "returnedTo", "notes"
    };

    public LoanRepository(DataStore store) { super(store, "loans"); }

    @Override protected String[] columns() { return COLUMNS; }

    @Override protected String idPrefix() { return "LN"; }

    @Override protected int idWidth() { return 6; }

    @Override protected String idOf(Loan l) { return l.getId(); }

    @Override protected Row toRow(Loan l) {
        return new Row()
                .put("id", l.getId())
                .put("isbn", l.getIsbn())
                .put("memberId", l.getMemberId())
                .put("issueDate", l.getIssueDate())
                .put("dueDate", l.getDueDate())
                .put("returnDate", l.getReturnDate())
                .put("status", l.getStatus())
                .put("renewals", l.getRenewals())
                .put("fine", l.getFine())
                .put("finePaid", l.getFinePaid())
                .put("issuedBy", l.getIssuedBy())
                .put("returnedTo", l.getReturnedTo())
                .put("notes", l.getNotes());
    }

    @Override protected Loan fromRow(Row r) {
        Loan l = new Loan();
        l.setId(r.str("id"));
        l.setIsbn(r.str("isbn"));
        l.setMemberId(r.str("memberId"));
        l.setIssueDate(r.date("issueDate"));
        l.setDueDate(r.date("dueDate"));
        l.setReturnDate(r.date("returnDate"));
        l.setStatus(LoanStatus.of(r.str("status")));
        l.setRenewals(r.i("renewals"));
        l.setFine(r.d("fine"));
        l.setFinePaid(r.d("finePaid"));
        l.setIssuedBy(r.str("issuedBy"));
        l.setReturnedTo(r.str("returnedTo"));
        l.setNotes(r.str("notes"));
        return l;
    }

    public List<Loan> findOpen() {
        return findSorted(Loan::isOpen, Comparator.comparing(Loan::getDueDate));
    }

    public List<Loan> findOpenByMember(String memberId) {
        return findWhere(l -> l.isOpen() && l.getMemberId().equals(memberId));
    }

    public List<Loan> findByMember(String memberId) {
        return findSorted(l -> l.getMemberId().equals(memberId),
                Comparator.comparing(Loan::getIssueDate).reversed());
    }

    public List<Loan> findByBook(String isbn) {
        return findWhere(l -> l.getIsbn().equals(isbn));
    }

    public List<Loan> findOverdue() {
        return findSorted(Loan::isOverdue, Comparator.comparing(Loan::getDueDate));
    }

    public List<Loan> findDueBetween(LocalDate from, LocalDate to) {
        return findWhere(l -> l.isOpen() && l.getDueDate() != null
                && !l.getDueDate().isBefore(from) && !l.getDueDate().isAfter(to));
    }

    public List<Loan> findWithUnpaidFines() {
        return findWhere(l -> l.getFineDue() > 0.001);
    }
}
