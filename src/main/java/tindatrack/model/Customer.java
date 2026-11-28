package tindatrack.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import tindatrack.exception.CreditLimitExceededException;
import tindatrack.util.Money;

/** A regular customer who may buy on credit (utang). Keeps their own ledger. */
public class Customer implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Unpaid balances with no payment for this many days are flagged as overdue. */
    public static final int OVERDUE_DAYS = 30;
    /** Credit limit given to new customers when the owner does not set one. */
    public static final double DEFAULT_CREDIT_LIMIT = 500;

    private final int id;
    private String name;
    private String contact;
    private String address;
    private double creditLimit;
    private final List<CreditTransaction> ledger = new ArrayList<>();

    public Customer(int id, String name, String contact, String address, double creditLimit) {
        this.id = id;
        setName(name);
        setContact(contact);
        setAddress(address);
        setCreditLimit(creditLimit);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name is required.");
        }
        this.name = name.trim();
    }

    public String getContact() {
        return contact;
    }

    public final void setContact(String contact) {
        this.contact = contact == null ? "" : contact.trim();
    }

    public String getAddress() {
        return address;
    }

    public final void setAddress(String address) {
        this.address = address == null ? "" : address.trim();
    }

    /** 0 means no limit. */
    public double getCreditLimit() {
        return creditLimit;
    }

    public final void setCreditLimit(double creditLimit) {
        if (creditLimit < 0) {
            throw new IllegalArgumentException("Credit limit cannot be negative (use 0 for no limit).");
        }
        this.creditLimit = Money.round(creditLimit);
    }

    public boolean hasLimit() {
        return creditLimit > 0;
    }

    public double getBalance() {
        double balance = 0;
        for (CreditTransaction t : ledger) {
            balance += t.getSignedAmount();
        }
        return Money.round(balance);
    }

    public boolean canCharge(double amount) {
        return !hasLimit() || getBalance() + amount <= creditLimit + 0.001;
    }

    public void charge(Charge charge) throws CreditLimitExceededException {
        if (!canCharge(charge.getAmount())) {
            throw new CreditLimitExceededException(name, creditLimit, getBalance(), charge.getAmount());
        }
        ledger.add(charge);
    }

    public void pay(Payment payment) {
        double balance = getBalance();
        if (balance <= 0) {
            throw new IllegalArgumentException(name + " has no unpaid utang.");
        }
        if (payment.getAmount() > balance + 0.001) {
            throw new IllegalArgumentException("Payment of " + Money.format(payment.getAmount())
                    + " is more than the balance of " + Money.format(balance) + ".");
        }
        ledger.add(payment);
    }

    public List<CreditTransaction> getLedger() {
        return Collections.unmodifiableList(ledger);
    }

    public LocalDateTime getLastPaymentDate() {
        LocalDateTime last = null;
        for (CreditTransaction t : ledger) {
            if (t instanceof Payment && (last == null || t.getDateTime().isAfter(last))) {
                last = t.getDateTime();
            }
        }
        return last;
    }

    /** Days since the last payment (or since the first utang if never paid). */
    public long getDaysSinceLastPayment() {
        if (getBalance() <= 0 || ledger.isEmpty()) {
            return 0;
        }
        LocalDateTime reference = getLastPaymentDate();
        if (reference == null) {
            reference = ledger.get(0).getDateTime();
        }
        return ChronoUnit.DAYS.between(reference.toLocalDate(), LocalDate.now());
    }

    public boolean isOverdue() {
        return getBalance() > 0 && getDaysSinceLastPayment() >= OVERDUE_DAYS;
    }

    public String getStatus() {
        double balance = getBalance();
        if (balance <= 0) {
            return "No utang";
        }
        if (isOverdue()) {
            return "OVERDUE";
        }
        if (hasLimit() && balance >= creditLimit) {
            return "At limit";
        }
        return "With utang";
    }

    @Override
    public String toString() {
        return name;
    }
}
