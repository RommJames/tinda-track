package tindatrack.payment;

import tindatrack.exception.PaymentException;
import tindatrack.model.Sale;

/**
 * Common interface for every way a customer can pay.
 * Checkout treats Cash and Utang the same way through this interface (polymorphism).
 */
public interface PaymentMethod {

    String getName();

    /** Completes payment for the sale, or throws if it cannot be paid this way. */
    void process(Sale sale) throws PaymentException;
}
