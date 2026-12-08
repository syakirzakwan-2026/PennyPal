package pennypal.service;

import pennypal.model.Expense;
import pennypal.model.ExpenseShare;
import pennypal.model.Settlement;
import pennypal.exception.InvalidExpenseException;

/**
 * Validates and creates expenses, calculates equal splits in integer
 * cents and hands the created expense back so SettlementManager can
 * generate obligations. All storage uses plain arrays and counters.
 */
public class ExpenseManager {

    private Expense[] expenses = new Expense[1000];
    private int expenseCount = 0;

    private ExpenseShare[] shares = new ExpenseShare[5000];
    private int shareCount = 0;

    private int nextExpenseNumber = 1;

    private GroupManager groupManager;
    private SettlementManager settlementManager;

    public ExpenseManager(GroupManager groupManager, SettlementManager settlementManager) {
        this.groupManager = groupManager;
        this.settlementManager = settlementManager;
    }

    public Expense[] getExpensesArray() {
        return expenses;
    }

    public int getExpenseCount() {
        return expenseCount;
    }

    public ExpenseShare[] getSharesArray() {
        return shares;
    }

    public int getShareCount() {
        return shareCount;
    }

    public int getNextExpenseNumber() {
        return nextExpenseNumber;
    }

    public void setNextExpenseNumber(int number) {
        this.nextExpenseNumber = number;
    }

    /** Used by FileManager when loading saved expenses. */
    public void addExpenseDirect(Expense expense) {
        if (expenseCount >= expenses.length) {
            throw new IllegalStateException("Expense storage is full.");
        }
        expenses[expenseCount] = expense;
        expenseCount++;
    }

    /** Used by FileManager when loading saved expense shares. */
    public void addShareDirect(ExpenseShare share) {
        if (shareCount >= shares.length) {
            throw new IllegalStateException("Expense share storage is full.");
        }
        shares[shareCount] = share;
        shareCount++;
    }

    public String generateExpenseId() {
        String id = String.format("E%03d", nextExpenseNumber);
        nextExpenseNumber++;
        return id;
    }

    public Expense findExpenseById(String id) {
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].getExpenseId().equals(id)) {
                return expenses[i];
            }
        }
        return null;
    }

    /**
     * Creates an equal-split expense.
     * Rules enforced: amount > 0, group exists, group has >= 2 members,
     * payer and every participant are members, no duplicate participant,
     * shares sum exactly to the total (remainder cents go to the first
     * participants in stable order).
     * Creates settlement obligations for every non-payer participant.
     */
    public Expense createEqualSplitExpense(String groupId, String description, long totalCents,
                                           String payerUserId, String[] participantUserIds,
                                           String expenseDate) throws InvalidExpenseException {
        if (description == null || description.trim().isEmpty() || description.contains("|")) {
            throw new InvalidExpenseException("Description cannot be empty and cannot contain '|'.");
        }
        if (totalCents <= 0) {
            throw new InvalidExpenseException("Expense amount must be greater than zero.");
        }
        if (groupManager.findGroupById(groupId) == null) {
            throw new InvalidExpenseException("Selected group does not exist.");
        }
        if (participantUserIds == null || participantUserIds.length < 2) {
            throw new InvalidExpenseException("Select at least two participants.");
        }
        if (groupManager.getMemberIds(groupId).length < 2) {
            throw new InvalidExpenseException("A group must have at least two members before expenses can be recorded.");
        }
        if (!groupManager.isMember(groupId, payerUserId)) {
            throw new InvalidExpenseException("Payer must be a member of the selected group.");
        }

        // duplicate-participant check using a plain String array scan
        for (int i = 0; i < participantUserIds.length; i++) {
            for (int j = i + 1; j < participantUserIds.length; j++) {
                if (participantUserIds[i].equals(participantUserIds[j])) {
                    throw new InvalidExpenseException("A participant must not appear more than once in one expense.");
                }
            }
        }
        for (int i = 0; i < participantUserIds.length; i++) {
            if (!groupManager.isMember(groupId, participantUserIds[i])) {
                throw new InvalidExpenseException("Participant " + participantUserIds[i]
                        + " is not a member of the selected group.");
            }
        }

        // --- equal split in cents, remainder to first participants ---
        long baseShare = totalCents / participantUserIds.length;
        long remainder = totalCents % participantUserIds.length;
        long[] shareCents = new long[participantUserIds.length];
        long sum = 0;
        for (int i = 0; i < shareCents.length; i++) {
            shareCents[i] = baseShare;
            if (i < remainder) {
                shareCents[i] += 1;
            }
            sum += shareCents[i];
        }
        if (sum != totalCents) {
            throw new InvalidExpenseException("Internal error: shares do not sum to the expense total.");
        }

        Expense expense = new Expense(generateExpenseId(), groupId, description.trim(),
                totalCents, "MYR", payerUserId, expenseDate);
        addExpenseDirect(expense);

        for (int i = 0; i < participantUserIds.length; i++) {
            ExpenseShare share = new ExpenseShare(expense.getExpenseId(), participantUserIds[i], shareCents[i]);
            addShareDirect(share);
            // the payer's own share is not owed to another person
            if (!participantUserIds[i].equals(payerUserId)) {
                settlementManager.createObligation(expense.getExpenseId(), participantUserIds[i],
                        payerUserId, shareCents[i], expenseDate);
            }
        }
        return expense;
    }

    /** Returns all shares (in stable order) belonging to one expense. */
    public ExpenseShare[] getSharesForExpense(String expenseId) {
        int matches = 0;
        for (int i = 0; i < shareCount; i++) {
            if (shares[i].getExpenseId().equals(expenseId)) {
                matches++;
            }
        }
        ExpenseShare[] result = new ExpenseShare[matches];
        int index = 0;
        for (int i = 0; i < shareCount; i++) {
            if (shares[i].getExpenseId().equals(expenseId)) {
                result[index] = shares[i];
                index++;
            }
        }
        return result;
    }

    /** Returns all expenses of one group, oldest first. */
    public Expense[] getExpensesForGroup(String groupId) {
        int matches = 0;
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].getGroupId().equals(groupId)) {
                matches++;
            }
        }
        Expense[] result = new Expense[matches];
        int index = 0;
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].getGroupId().equals(groupId)) {
                result[index] = expenses[i];
                index++;
            }
        }
        return result;
    }

    /** Converts cents to a display string like "1234 -> 12.34". */
    public static String centsToString(long cents) {
        long abs = cents < 0 ? -cents : cents;
        String s = String.valueOf(abs);
        while (s.length() < 3) {
            s = "0" + s;
        }
        String whole = s.substring(0, s.length() - 2);
        String frac = s.substring(s.length() - 2);
        String sign = cents < 0 ? "-" : "";
        return sign + whole + "." + frac;
    }
}
