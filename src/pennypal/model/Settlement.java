package pennypal.model;

/** A settlement obligation: one user owes another for part of an expense. */
public class Settlement {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PAID = "PAID";
    public static final String STATUS_DISPUTED = "DISPUTED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    private String settlementId;
    private String expenseId;
    private String debtorUserId;
    private String creditorUserId;
    private long amountInCents;
    private String dueDate;
    private String status;
    private String paidDate;
    private String receiptName;

    public Settlement(String settlementId, String expenseId, String debtorUserId,
                      String creditorUserId, long amountInCents, String dueDate,
                      String status, String paidDate) {
        this.settlementId = settlementId;
        this.expenseId = expenseId;
        this.debtorUserId = debtorUserId;
        this.creditorUserId = creditorUserId;
        this.amountInCents = amountInCents;
        this.dueDate = dueDate;
        this.status = status;
        this.paidDate = paidDate;
    }

    public String getSettlementId() {
        return settlementId;
    }

    public String getExpenseId() {
        return expenseId;
    }

    public String getDebtorUserId() {
        return debtorUserId;
    }

    public String getCreditorUserId() {
        return creditorUserId;
    }

    public long getAmountInCents() {
        return amountInCents;
    }

    public String getDueDate() {
        return dueDate;
    }

    public String getStatus() {
        return status;
    }

    public String getPaidDate() {
        return paidDate;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setPaidDate(String paidDate) {
        this.paidDate = paidDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public void setAmountInCents(long amountInCents) {
        this.amountInCents = amountInCents;
    }

    public String getReceiptName() {
        return receiptName;
    }

    public void setReceiptName(String receiptName) {
        this.receiptName = receiptName;
    }
}
