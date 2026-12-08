package pennypal.exception;

/** Thrown when an expense fails validation (bad amount, payer, participants, etc.). */
public class InvalidExpenseException extends Exception {
    public InvalidExpenseException(String message) {
        super(message);
    }
}
