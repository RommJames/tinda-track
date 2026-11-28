package tindatrack.exception;

import tindatrack.util.Money;

/** Thrown when an utang purchase would go over the customer's credit limit. */
public class CreditLimitExceededException extends PaymentException {

    private static final long serialVersionUID = 1L;

    public CreditLimitExceededException(String customerName, double limit, double balance, double amount) {
        super("Credit limit reached for " + customerName + ".\n"
                + "Limit: " + Money.format(limit)
                + "\nCurrent utang: " + Money.format(balance)
                + "\nThis purchase: " + Money.format(amount)
                + "\nAvailable credit: " + Money.format(Math.max(0, limit - balance)));
    }
}
