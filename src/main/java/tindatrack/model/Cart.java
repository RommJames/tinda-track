package tindatrack.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import tindatrack.exception.InsufficientStockException;
import tindatrack.util.Money;

/** The items a customer is about to buy. Lives only in memory until checkout. */
public class Cart {

    private final List<SaleItem> items = new ArrayList<>();

    public void add(Product product, int quantity) throws InsufficientStockException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        SaleItem existing = find(product.getId());
        int alreadyInCart = existing == null ? 0 : existing.getQuantity();
        if (alreadyInCart + quantity > product.getStock()) {
            throw new InsufficientStockException(product.getName(), product.getStock(), alreadyInCart + quantity);
        }
        if (existing != null) {
            existing.addQuantity(quantity);
        } else {
            items.add(new SaleItem(product.getId(), product.getName(), product.getPrice(), quantity));
        }
    }

    private SaleItem find(int productId) {
        for (SaleItem item : items) {
            if (item.getProductId() == productId) {
                return item;
            }
        }
        return null;
    }

    public void remove(int index) {
        items.remove(index);
    }

    public void clear() {
        items.clear();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public List<SaleItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public double getTotal() {
        double total = 0;
        for (SaleItem item : items) {
            total += item.getSubtotal();
        }
        return Money.round(total);
    }
}
