package tindatrack.exception;

/** Thrown when a sale asks for more items than are in stock. */
public class InsufficientStockException extends StoreException {

    private static final long serialVersionUID = 1L;

    public InsufficientStockException(String productName, int available, int requested) {
        super("Not enough stock for \"" + productName + "\". Available: " + available
                + ", requested: " + requested + ".");
    }
}
