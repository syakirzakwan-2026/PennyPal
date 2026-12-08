package pennypal.exception;

/** Thrown when registering a user ID or email that already exists. */
public class DuplicateUserException extends Exception {
    public DuplicateUserException(String message) {
        super(message);
    }
}
