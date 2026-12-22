package ticket.booking.services;

/** Thrown when a request is rejected because of bad input or a business rule. */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
