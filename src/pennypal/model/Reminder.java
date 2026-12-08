package pennypal.model;

/** An in-app reminder about a pending or overdue settlement. */
public class Reminder {

    public static final String STATUS_UNREAD = "UNREAD";
    public static final String STATUS_READ = "READ";

    private String reminderId;
    private String settlementId;
    private String recipientUserId;
    private String message;
    private String reminderDate;
    private String status;

    public Reminder(String reminderId, String settlementId, String recipientUserId,
                    String message, String reminderDate, String status) {
        this.reminderId = reminderId;
        this.settlementId = settlementId;
        this.recipientUserId = recipientUserId;
        this.message = message;
        this.reminderDate = reminderDate;
        this.status = status;
    }

    public String getReminderId() {
        return reminderId;
    }

    public String getSettlementId() {
        return settlementId;
    }

    public String getRecipientUserId() {
        return recipientUserId;
    }

    public String getMessage() {
        return message;
    }

    public String getReminderDate() {
        return reminderDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
