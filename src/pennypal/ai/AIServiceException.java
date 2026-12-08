package pennypal.ai;

/** Custom checked exception for any AI service failure (missing key, network, bad response). */
public class AIServiceException extends Exception {
    public AIServiceException(String message) {
        super(message);
    }

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
