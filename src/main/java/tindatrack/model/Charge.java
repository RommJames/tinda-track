package tindatrack.model;

import java.time.LocalDateTime;

/** Goods taken on credit (utang). Increases the customer's balance. */
public class Charge extends CreditTransaction {

    private static final long serialVersionUID = 1L;

    /** The sale this charge came from, or 0 if entered manually. */
    private final int saleId;

    public Charge(int id, LocalDateTime dateTime, double amount, int saleId, String note) {
        super(id, dateTime, amount, note);
        this.saleId = saleId;
    }

    public int getSaleId() {
        return saleId;
    }

    @Override
    public String getType() {
        return "Utang";
    }

    @Override
    public double getSignedAmount() {
        return getAmount();
    }
}
