package tindatrack.model;

import java.time.LocalDateTime;

/** Money paid back by the customer. Reduces the balance. */
public class Payment extends CreditTransaction {

    private static final long serialVersionUID = 1L;

    public Payment(int id, LocalDateTime dateTime, double amount, String note) {
        super(id, dateTime, amount, note);
    }

    @Override
    public String getType() {
        return "Payment";
    }

    @Override
    public double getSignedAmount() {
        return -getAmount();
    }
}
