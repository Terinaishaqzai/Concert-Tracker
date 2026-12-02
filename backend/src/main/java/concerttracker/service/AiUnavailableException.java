package concerttracker.service;

/** Thrown when the AI service cannot be reached or gives no usable answer. */
public class AiUnavailableException extends Exception {

    /** Creates the exception with a short reason. */
    public AiUnavailableException(String message) {
        super(message);
    }

    /** Creates the exception with a short reason and the original cause. */
    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
