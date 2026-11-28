package tindatrack.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import tindatrack.util.Money;

/**
 * One line in a customer's utang ledger. Abstract: a line is either a Charge
 * (adds to the balance) or a Payment (reduces it).
 */
public abstract class CreditTransaction implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final LocalDateTime dateTime;
    private final double amount;
    private final String note;

    protected CreditTransaction(int id, LocalDateTime dateTime, double amount, String note) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        this.id = id;
        this.dateTime = dateTime;
        this.amount = Money.round(amount);
        this.note = note == null ? "" : note.trim();
    }

    public int getId() {
        return id;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public double getAmount() {
        return amount;
    }

    public String getNote() {
        return note;
    }

    /** "Utang" or "Payment". */
    public abstract String getType();

    /** Positive for charges, negative for payments. */
    public abstract double getSignedAmount();
}
