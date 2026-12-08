package pennypal.service;

import pennypal.model.Reminder;
import pennypal.model.Settlement;

/**
 * Generates in-app reminders for pending settlements that approach or
 * pass their due date, avoiding duplicate reminders for the same
 * settlement and reminder type. Plain arrays and counters only.
 */
public class ReminderManager {

    private Reminder[] reminders = new Reminder[1000];
    private int reminderCount = 0;

    private int nextReminderNumber = 1;

    private SettlementManager settlementManager;

    public ReminderManager(SettlementManager settlementManager, UserManager userManager) {
        this.settlementManager = settlementManager;
    }

    public Reminder[] getRemindersArray() {
        return reminders;
    }

    public int getReminderCount() {
        return reminderCount;
    }

    public int getNextReminderNumber() {
        return nextReminderNumber;
    }

    public void setNextReminderNumber(int number) {
        this.nextReminderNumber = number;
    }

    /** Used by FileManager when loading saved reminders. */
    public void addReminderDirect(Reminder reminder) {
        if (reminderCount >= reminders.length) {
            throw new IllegalStateException("Reminder storage is full.");
        }
        reminders[reminderCount] = reminder;
        reminderCount++;
    }

    public String generateReminderId() {
        String id = String.format("R%03d", nextReminderNumber);
        nextReminderNumber++;
        return id;
    }

    /** True when a reminder of the same type already exists for this settlement. */
    public boolean hasReminderOfType(String settlementId, String typeTag) {
        for (int i = 0; i < reminderCount; i++) {
            if (reminders[i].getSettlementId().equals(settlementId)
                    && reminders[i].getMessage().contains(typeTag)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks all pending settlements and creates reminders:
     * - "DUE SOON" when due within 3 days,
     * - "OVERDUE" when the due date has passed.
     * Pending settlements before their due window are left alone.
     */
    public void generateDueReminders(String todayDate) {
        Settlement[] all = settlementManager.getSettlementsArray();
        int count = settlementManager.getSettlementCount();
        for (int i = 0; i < count; i++) {
            Settlement s = all[i];
            if (!s.getStatus().equals(Settlement.STATUS_PENDING)) {
                continue;
            }

            int cmp = DateUtil.compareDates(todayDate, s.getDueDate());
            if (cmp > 0) {
                if (!hasReminderOfType(s.getSettlementId(), "OVERDUE")) {
                    addReminderDirect(new Reminder(generateReminderId(), s.getSettlementId(),
                            s.getCreditorUserId(),
                            "OVERDUE: " + s.getDebtorUserId() + " owes "
                                    + ExpenseManager.centsToString(s.getAmountInCents())
                                    + " (due " + s.getDueDate() + ")",
                            todayDate, Reminder.STATUS_UNREAD));
                }
            } else {
                long daysLeft = DateUtil.toDayNumber(s.getDueDate()) - DateUtil.toDayNumber(todayDate);
                if (daysLeft <= 3 && !hasReminderOfType(s.getSettlementId(), "DUE SOON")) {
                    addReminderDirect(new Reminder(generateReminderId(), s.getSettlementId(),
                            s.getDebtorUserId(),
                            "DUE SOON: you owe " + s.getCreditorUserId() + " "
                                    + ExpenseManager.centsToString(s.getAmountInCents())
                                    + " by " + s.getDueDate(),
                            todayDate, Reminder.STATUS_UNREAD));
                }
            }
        }
    }

    /** Reminders addressed to one user. */
    public Reminder[] getRemindersForUser(String userId) {
        int matches = 0;
        for (int i = 0; i < reminderCount; i++) {
            if (reminders[i].getRecipientUserId().equals(userId)) {
                matches++;
            }
        }
        Reminder[] result = new Reminder[matches];
        int index = 0;
        for (int i = 0; i < reminderCount; i++) {
            if (reminders[i].getRecipientUserId().equals(userId)) {
                result[index] = reminders[i];
                index++;
            }
        }
        return result;
    }

    public void markReminderRead(String reminderId) {
        for (int i = 0; i < reminderCount; i++) {
            if (reminders[i].getReminderId().equals(reminderId)) {
                reminders[i].setStatus(Reminder.STATUS_READ);
            }
        }
    }
}
