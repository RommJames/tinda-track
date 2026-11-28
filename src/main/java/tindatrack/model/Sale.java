package tindatrack.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import tindatrack.util.Money;

/** A completed transaction, paid in cash or charged as utang. */
public class Sale implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final LocalDateTime dateTime;
    private final List<SaleItem> items = new ArrayList<>();
    private final String cashier;

    private String paymentMethod;
    private double amountTendered;
    private double change;
    private Integer customerId;
    private String customerName;
    private double customerBalanceAfter;

    public Sale(int id, LocalDateTime dateTime, List<SaleItem> cartItems, String cashier) {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("A sale needs at least one item.");
        }
        this.id = id;
        this.dateTime = dateTime;
        this.cashier = cashier;
        for (SaleItem item : cartItems) {
            items.add(item.copy());
        }
    }

    /** Called by a PaymentMethod once payment succeeds. */
    public void recordPayment(String method, double tendered, double change, Customer customer) {
        this.paymentMethod = method;
        this.amountTendered = Money.round(tendered);
        this.change = Money.round(change);
        if (customer != null) {
            this.customerId = customer.getId();
            this.customerName = customer.getName();
            this.customerBalanceAfter = customer.getBalance();
        }
    }

    public int getId() {
        return id;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public List<SaleItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public String getCashier() {
        return cashier;
    }

    public double getTotal() {
        double total = 0;
        for (SaleItem item : items) {
            total += item.getSubtotal();
        }
        return Money.round(total);
    }

    public int getItemCount() {
        int count = 0;
        for (SaleItem item : items) {
            count += item.getQuantity();
        }
        return count;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public double getAmountTendered() {
        return amountTendered;
    }

    public double getChange() {
        return change;
    }

    public boolean isCredit() {
        return customerId != null;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public double getCustomerBalanceAfter() {
        return customerBalanceAfter;
    }
}
