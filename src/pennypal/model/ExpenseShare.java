package pennypal.model;

/** One participant's allocated share of an expense, in integer cents. */
public class ExpenseShare {

    private String expenseId;
    private String participantUserId;
    private long shareInCents;

    public ExpenseShare(String expenseId, String participantUserId, long shareInCents) {
        this.expenseId = expenseId;
        this.participantUserId = participantUserId;
        this.shareInCents = shareInCents;
    }

    public String getExpenseId() {
        return expenseId;
    }

    public String getParticipantUserId() {
        return participantUserId;
    }

    public long getShareInCents() {
        return shareInCents;
    }
}
