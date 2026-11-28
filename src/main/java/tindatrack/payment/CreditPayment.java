package tindatrack.payment;

import tindatrack.exception.PaymentException;
import tindatrack.model.Charge;
import tindatrack.model.Customer;
import tindatrack.model.Sale;

/** "Ilista mo na lang": charges the sale to a customer's utang. */
public class CreditPayment implements PaymentMethod {

    private final Customer customer;
    private final int transactionId;

    public CreditPayment(Customer customer, int transactionId) {
        if (customer == null) {
            throw new IllegalArgumentException("Select a customer for utang.");
        }
        this.customer = customer;
        this.transactionId = transactionId;
    }

    @Override
    public String getName() {
        return "Utang";
    }

    @Override
    public void process(Sale sale) throws PaymentException {
        Charge charge = new Charge(transactionId, sale.getDateTime(), sale.getTotal(), sale.getId(),
                "Sale #" + sale.getId());
        customer.charge(charge); // throws CreditLimitExceededException if over the limit
        sale.recordPayment(getName(), 0, 0, customer);
    }
}
