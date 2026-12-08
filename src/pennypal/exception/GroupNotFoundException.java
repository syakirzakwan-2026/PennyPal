package pennypal.exception;

/** Thrown when a group ID cannot be found or access is not allowed. */
public class GroupNotFoundException extends Exception {
    public GroupNotFoundException(String message) {
        super(message);
    }
}
