package tindatrack.model;

import java.io.Serializable;
import tindatrack.exception.InsufficientStockException;
import tindatrack.util.Money;

/** An item sold in the store. Price and stock are protected by validation (encapsulation). */
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private String name;
    private String category;
    private double price;
    private int stock;
    private int reorderLevel;

    public Product(int id, String name, String category, double price, int stock, int reorderLevel) {
        this.id = id;
        setName(name);
        setCategory(category);
        setPrice(price);
        setStock(stock);
        setReorderLevel(reorderLevel);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product name is required.");
        }
        this.name = name.trim();
    }

    public String getCategory() {
        return category;
    }

    public final void setCategory(String category) {
        this.category = (category == null || category.trim().isEmpty()) ? "General" : category.trim();
    }

    public double getPrice() {
        return price;
    }

    public final void setPrice(double price) {
        if (price <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }
        this.price = Money.round(price);
    }

    public int getStock() {
        return stock;
    }

    public final void setStock(int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
        this.stock = stock;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public final void setReorderLevel(int reorderLevel) {
        if (reorderLevel < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative.");
        }
        this.reorderLevel = reorderLevel;
    }

    public boolean isLowStock() {
        return stock <= reorderLevel;
    }

    public boolean isOutOfStock() {
        return stock == 0;
    }

    public String getStockStatus() {
        if (isOutOfStock()) {
            return "OUT OF STOCK";
        }
        return isLowStock() ? "Low stock" : "OK";
    }

    public void addStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Restock quantity must be greater than zero.");
        }
        stock += quantity;
    }

    public void deductStock(int quantity) throws InsufficientStockException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if (quantity > stock) {
            throw new InsufficientStockException(name, stock, quantity);
        }
        stock -= quantity;
    }

    @Override
    public String toString() {
        return name;
    }
}
