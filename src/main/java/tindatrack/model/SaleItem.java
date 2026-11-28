package tindatrack.model;

import java.io.Serializable;
import tindatrack.util.Money;

/** One line in a sale or cart: product, price at the time of sale, and quantity. */
public class SaleItem implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int productId;
    private final String productName;
    private final double unitPrice;
    private int quantity;

    public SaleItem(int productId, String productName, double unitPrice, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public SaleItem copy() {
        return new SaleItem(productId, productName, unitPrice, quantity);
    }

    public int getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    void addQuantity(int more) {
        quantity += more;
    }

    public double getSubtotal() {
        return Money.round(unitPrice * quantity);
    }
}
