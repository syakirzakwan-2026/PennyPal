package pennypal.exception;

/** Thrown when a settlement action fails validation (overpayment, unknown ID, etc.). */
public class InvalidSettlementException extends Exception {
    public InvalidSettlementException(String message) {
        super(message);
    }
}
