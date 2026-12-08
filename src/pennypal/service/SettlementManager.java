package pennypal.service;

import pennypal.model.Settlement;
import pennypal.exception.InvalidSettlementException;

/**
 * Stores settlement obligations and payments, calculates outstanding
 * balances and the eligible on-time reliability percentage.
 * Plain arrays and counters only.
 */
public class SettlementManager {

    private Settlement[] settlements = new Settlement[2000];
    private int settlementCount = 0;

    private int nextSettlementNumber = 1;

    public SettlementManager() {
    }

    public Settlement[] getSettlementsArray() {
        return settlements;
    }

    public int getSettlementCount() {
        return settlementCount;
    }

    public int getNextSettlementNumber() {
        return nextSettlementNumber;
    }

    public void setNextSettlementNumber(int number) {
        this.nextSettlementNumber = number;
    }

    /** Used by FileManager when loading saved settlements. */
    public void addSettlementDirect(Settlement settlement) {
        if (settlementCount >= settlements.length) {
            throw new IllegalStateException("Settlement storage is full.");
        }
        settlements[settlementCount] = settlement;
        settlementCount++;
    }

    public String generateSettlementId() {
        String id = String.format("ST%03d", nextSettlementNumber);
        nextSettlementNumber++;
        return id;
    }

    /**
     * Called by ExpenseManager after a split: one obligation per
     * non-payer participant. Due date = expense date + 7 days.
     */
    public void createObligation(String expenseId, String debtorUserId,
                                 String creditorUserId, long amountInCents, String expenseDate) {
        Settlement settlement = new Settlement(generateSettlementId(), expenseId,
                debtorUserId, creditorUserId, amountInCents,
                DateUtil.addDays(expenseDate, 7), Settlement.STATUS_PENDING, "");
        addSettlementDirect(settlement);
    }

    public Settlement findSettlementById(String id) {
        for (int i = 0; i < settlementCount; i++) {
            if (settlements[i].getSettlementId().equals(id)) {
                return settlements[i];
            }
        }
        return null;
    }

    /** Total a debtor still owes a creditor across all active (non-paid, non-cancelled) settlements. */
    public long getOutstandingCents(String debtorUserId, String creditorUserId) {
        long total = 0;
        for (int i = 0; i < settlementCount; i++) {
            Settlement s = settlements[i];
            if (s.getDebtorUserId().equals(debtorUserId)
                    && s.getCreditorUserId().equals(creditorUserId)
                    && !s.getStatus().equals(Settlement.STATUS_PAID)
                    && !s.getStatus().equals(Settlement.STATUS_CANCELLED)) {
                total += s.getAmountInCents();
            }
        }
        return total;
    }

    /** All settlements where the user is debtor or creditor. */
    public Settlement[] getSettlementsForUser(String userId) {
        int matches = 0;
        for (int i = 0; i < settlementCount; i++) {
            if (settlements[i].getDebtorUserId().equals(userId)
                    || settlements[i].getCreditorUserId().equals(userId)) {
                matches++;
            }
        }
        Settlement[] result = new Settlement[matches];
        int index = 0;
        for (int i = 0; i < settlementCount; i++) {
            if (settlements[i].getDebtorUserId().equals(userId)
                    || settlements[i].getCreditorUserId().equals(userId)) {
                result[index] = settlements[i];
                index++;
            }
        }
        return result;
    }

    /**
     * Records a payment. The payment amount is deducted from the
     * settlement amount; the status becomes PAID when fully settled.
     * Payment cannot exceed the outstanding amount of the record.
     */
    public void recordPayment(String settlementId, long amountCents, String paidDate)
            throws InvalidSettlementException {
        recordPayment(settlementId, amountCents, paidDate, "");
    }

    /** Records a payment with an optional receipt file name. */
    public void recordPayment(String settlementId, long amountCents, String paidDate, String receiptName)
            throws InvalidSettlementException {
        Settlement settlement = findSettlementById(settlementId);
        if (settlement == null) {
            throw new InvalidSettlementException("Settlement record not found: " + settlementId);
        }
        if (amountCents <= 0) {
            throw new InvalidSettlementException("Payment amount must be greater than zero.");
        }
        if (settlement.getStatus().equals(Settlement.STATUS_PAID)) {
            throw new InvalidSettlementException("This settlement is already fully paid.");
        }
        if (settlement.getStatus().equals(Settlement.STATUS_DISPUTED)
                || settlement.getStatus().equals(Settlement.STATUS_CANCELLED)) {
            throw new InvalidSettlementException("A disputed or cancelled settlement cannot accept payments.");
        }
        if (amountCents > settlement.getAmountInCents()) {
            throw new InvalidSettlementException("Payment cannot exceed the outstanding amount of "
                    + ExpenseManager.centsToString(settlement.getAmountInCents()) + ".");
        }
        long remaining = settlement.getAmountInCents() - amountCents;
        settlement.setPaidDate(paidDate);
        if (receiptName != null && !receiptName.trim().isEmpty()) {
            settlement.setReceiptName(receiptName.trim());
        }
        if (remaining == 0) {
            settlement.setStatus(Settlement.STATUS_PAID);
        } else {
            // partial payment: keep PENDING with the remaining amount
            settlement.setAmountInCents(remaining);
        }
    }

    /**
     * Reliability percentage over eligible settled records:
     * paid on/before due date counts as on-time; paid after due date is late.
     * Pending, disputed and cancelled records are excluded.
     * Returns {onTimePercentX100, eligibleCount} as a long[2], or null
     * when there are no eligible records ("Not enough history").
     */
    public long[] calculateReliability() {
        long eligible = 0;
        long onTime = 0;
        for (int i = 0; i < settlementCount; i++) {
            Settlement s = settlements[i];
            if (s.getStatus().equals(Settlement.STATUS_PAID) && s.getPaidDate() != null
                    && !s.getPaidDate().isEmpty()) {
                eligible++;
                if (DateUtil.compareDates(s.getPaidDate(), s.getDueDate()) <= 0) {
                    onTime++;
                }
            }
        }
        if (eligible == 0) {
            return null;
        }
        long percentX100 = (onTime * 10000) / eligible; // percent with 2 decimals
        return new long[]{percentX100, eligible};
    }
}
