package tindatrack.exception;

/** Thrown when a payment cannot be completed (e.g. not enough cash). */
public class PaymentException extends StoreException {

    private static final long serialVersionUID = 1L;

    public PaymentException(String message) {
        super(message);
    }
}
