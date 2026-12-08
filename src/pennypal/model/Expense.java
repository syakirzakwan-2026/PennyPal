package pennypal.model;

/**
 * A shared expense. Money is stored as integer cents to avoid
 * floating-point rounding errors (e.g. RM200.00 = 20000 cents).
 */
public class Expense {

    private String expenseId;
    private String groupId;
    private String description;
    private long totalCents;
    private String currency;
    private String payerUserId;
    private String expenseDate;

    public Expense(String expenseId, String groupId, String description, long totalCents,
                   String currency, String payerUserId, String expenseDate) {
        this.expenseId = expenseId;
        this.groupId = groupId;
        this.description = description;
        this.totalCents = totalCents;
        this.currency = currency;
        this.payerUserId = payerUserId;
        this.expenseDate = expenseDate;
    }

    public String getExpenseId() {
        return expenseId;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getDescription() {
        return description;
    }

    public long getTotalCents() {
        return totalCents;
    }

    public String getCurrency() {
        return currency;
    }

    public String getPayerUserId() {
        return payerUserId;
    }

    public String getExpenseDate() {
        return expenseDate;
    }
}
