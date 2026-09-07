package com.library.model;

import com.library.util.Dates;

import java.time.LocalDate;

/** One borrowing transaction: a copy of a title held by a member. */
public class Loan {

    private String id;
    private String isbn;
    private String memberId;
    private LocalDate issueDate = LocalDate.now();
    private LocalDate dueDate;
    private LocalDate returnDate;
    private LoanStatus status = LoanStatus.ACTIVE;
    private int renewals;
    private double fine;
    private double finePaid;
    private String issuedBy;
    private String returnedTo;
    private String notes = "";

    public Loan() { }

    public Loan(String id, String isbn, String memberId, LocalDate issueDate, LocalDate dueDate) {
        this.id = id;
        this.isbn = isbn;
        this.memberId = memberId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }

    public LoanStatus getStatus() { return status; }
    public void setStatus(LoanStatus status) { this.status = status; }

    public int getRenewals() { return renewals; }
    public void setRenewals(int renewals) { this.renewals = renewals; }
    public void incrementRenewals() { this.renewals++; }

    public double getFine() { return fine; }
    public void setFine(double fine) { this.fine = fine; }

    public double getFinePaid() { return finePaid; }
    public void setFinePaid(double finePaid) { this.finePaid = finePaid; }

    public double getFineDue() { return Math.max(0, fine - finePaid); }

    public String getIssuedBy() { return issuedBy; }
    public void setIssuedBy(String issuedBy) { this.issuedBy = issuedBy; }

    public String getReturnedTo() { return returnedTo; }
    public void setReturnedTo(String returnedTo) { this.returnedTo = returnedTo; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes == null ? "" : notes; }

    public boolean isOpen() { return status.isOpen(); }

    /** Days past the due date, measured against today for open loans and the return date otherwise. */
    public long getDaysOverdue() {
        LocalDate reference = returnDate != null ? returnDate : Dates.today();
        return Dates.daysOverdue(dueDate, reference);
    }

    public boolean isOverdue() { return isOpen() && getDaysOverdue() > 0; }

    @Override public String toString() { return id + " / " + isbn + " / " + memberId; }
}
