package tindatrack.payment;

import tindatrack.exception.PaymentException;
import tindatrack.model.Sale;
import tindatrack.util.Money;

/** Payment in cash. Computes the change. */
public class CashPayment implements PaymentMethod {

    private final double amountTendered;

    public CashPayment(double amountTendered) {
        this.amountTendered = Money.round(amountTendered);
    }

    @Override
    public String getName() {
        return "Cash";
    }

    @Override
    public void process(Sale sale) throws PaymentException {
        double total = sale.getTotal();
        if (amountTendered + 0.001 < total) {
            throw new PaymentException("Not enough cash. The total is " + Money.format(total)
                    + " but only " + Money.format(amountTendered) + " was received.");
        }
        sale.recordPayment(getName(), amountTendered, amountTendered - total, null);
    }
}
