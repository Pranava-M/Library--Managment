package com.library.model;

import java.time.LocalDateTime;

/** A receipt for a fine that was collected or waived. */
public class Payment {

    private String id;
    private String memberId;
    private String loanId;
    private double amount;
    private String method = "CASH";
    private boolean waiver;
    private LocalDateTime paidAt = LocalDateTime.now();
    private String collectedBy;
    private String remarks = "";

    public Payment() { }

    public Payment(String id, String memberId, String loanId, double amount) {
        this.id = id;
        this.memberId = memberId;
        this.loanId = loanId;
        this.amount = amount;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getLoanId() { return loanId; }
    public void setLoanId(String loanId) { this.loanId = loanId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public boolean isWaiver() { return waiver; }
    public void setWaiver(boolean waiver) { this.waiver = waiver; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public String getCollectedBy() { return collectedBy; }
    public void setCollectedBy(String collectedBy) { this.collectedBy = collectedBy; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks == null ? "" : remarks; }
}
