package tindatrack.service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import tindatrack.data.DataStore;
import tindatrack.data.StoreData;
import tindatrack.exception.InsufficientStockException;
import tindatrack.exception.StoreException;
import tindatrack.model.Cart;
import tindatrack.model.Customer;
import tindatrack.model.Owner;
import tindatrack.model.Payment;
import tindatrack.model.Product;
import tindatrack.model.Sale;
import tindatrack.model.SaleItem;
import tindatrack.model.Staff;
import tindatrack.model.User;
import tindatrack.payment.CashPayment;
import tindatrack.payment.CreditPayment;
import tindatrack.payment.PaymentMethod;
import tindatrack.report.SalesReport;

/**
 * The business logic layer. The GUI only talks to this class; this class checks
 * permissions, applies the store's rules, and saves changes to the local file.
 */
public class StoreService {

    private final DataStore store;
    private User currentUser;

    public StoreService(DataStore store) {
        this.store = store;
    }

    private StoreData data() {
        return store.getData();
    }

    private void save() throws StoreException {
        try {
            store.save();
        } catch (IOException e) {
            throw new StoreException("Could not save data to the computer: " + e.getMessage(), e);
        }
    }

    private void require(boolean allowed, String action) throws StoreException {
        if (!allowed) {
            throw new StoreException("Your account (" + currentUser.getRole() + ") is not allowed to " + action + ".");
        }
    }

    private static boolean matches(String text, String query) {
        return text != null && text.toLowerCase().contains(query);
    }

    // ------------------------------------------------------------------ Login

    public User login(String username, String password) {
        for (User u : data().getUsers()) {
            if (u.getUsername().equalsIgnoreCase(username.trim()) && u.checkPassword(password)) {
                currentUser = u;
                return u;
            }
        }
        return null;
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void changeOwnPassword(String currentPassword, String newPassword) throws StoreException {
        if (!currentUser.checkPassword(currentPassword)) {
            throw new StoreException("Your current password is incorrect.");
        }
        currentUser.setPassword(newPassword);
        save();
    }

    // --------------------------------------------------------- Store settings

    public String getStoreName() {
        return data().getStoreName();
    }

    public String getStoreAddress() {
        return data().getStoreAddress();
    }

    public void updateStoreInfo(String name, String address) throws StoreException {
        require(currentUser.canManageUsers(), "change store settings");
        if (name == null || name.trim().isEmpty()) {
            throw new StoreException("Store name is required.");
        }
        data().setStoreName(name.trim());
        data().setStoreAddress(address == null ? "" : address.trim());
        save();
    }

    public String getDataFileLocation() {
        return store.getDataFile().toAbsolutePath().normalize().toString();
    }

    // --------------------------------------------------------------- Products

    public List<Product> getProducts() {
        List<Product> list = new ArrayList<>(data().getProducts());
        list.sort(Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public List<Product> searchProducts(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<Product> result = new ArrayList<>();
        for (Product p : getProducts()) {
            if (q.isEmpty() || matches(p.getName(), q) || matches(p.getCategory(), q)) {
                result.add(p);
            }
        }
        return result;
    }

    public List<Product> getLowStockProducts() {
        List<Product> result = new ArrayList<>();
        for (Product p : getProducts()) {
            if (p.isLowStock()) {
                result.add(p);
            }
        }
        return result;
    }

    public List<String> getCategories() {
        TreeSet<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Product p : data().getProducts()) {
            set.add(p.getCategory());
        }
        return new ArrayList<>(set);
    }

    public Product findProduct(int id) {
        for (Product p : data().getProducts()) {
            if (p.getId() == id) {
                return p;
            }
        }
        return null;
    }

    private void checkDuplicateName(String name, int ignoreId) throws StoreException {
        for (Product p : data().getProducts()) {
            if (p.getId() != ignoreId && p.getName().equalsIgnoreCase(name.trim())) {
                throw new StoreException("A product named \"" + p.getName() + "\" already exists.");
            }
        }
    }

    public Product addProduct(String name, String category, double price, int stock, int reorderLevel)
            throws StoreException {
        require(currentUser.canManageProducts(), "add products");
        Product p = new Product(0, name, category, price, stock, reorderLevel); // validates input
        checkDuplicateName(p.getName(), -1);
        p = new Product(data().nextProductId(), name, category, price, stock, reorderLevel);
        data().getProducts().add(p);
        save();
        return p;
    }

    public void updateProduct(Product product, String name, String category, double price, int stock,
            int reorderLevel) throws StoreException {
        require(currentUser.canManageProducts(), "edit products");
        new Product(product.getId(), name, category, price, stock, reorderLevel); // validate first
        checkDuplicateName(name, product.getId());
        product.setName(name);
        product.setCategory(category);
        product.setPrice(price);
        product.setStock(stock);
        product.setReorderLevel(reorderLevel);
        save();
    }

    public void deleteProduct(Product product) throws StoreException {
        require(currentUser.canManageProducts(), "delete products");
        data().getProducts().remove(product);
        save();
    }

    public void restock(Product product, int quantity) throws StoreException {
        require(currentUser.canManageProducts(), "restock products");
        product.addStock(quantity);
        save();
    }

    // -------------------------------------------------------------- Customers

    public List<Customer> getCustomers() {
        List<Customer> list = new ArrayList<>(data().getCustomers());
        list.sort(Comparator.comparing(Customer::getName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public List<Customer> searchCustomers(String query, boolean withBalanceOnly) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<Customer> result = new ArrayList<>();
        for (Customer c : getCustomers()) {
            boolean textOk = q.isEmpty() || matches(c.getName(), q) || matches(c.getContact(), q)
                    || matches(c.getAddress(), q);
            if (textOk && (!withBalanceOnly || c.getBalance() > 0)) {
                result.add(c);
            }
        }
        return result;
    }

    public double getTotalOutstanding() {
        double total = 0;
        for (Customer c : data().getCustomers()) {
            total += Math.max(0, c.getBalance());
        }
        return total;
    }

    public Customer addCustomer(String name, String contact, String address, double creditLimit)
            throws StoreException {
        require(currentUser.canManageCredit() || creditLimit == Customer.DEFAULT_CREDIT_LIMIT,
                "set credit limits");
        new Customer(0, name, contact, address, creditLimit); // validate first
        Customer c = new Customer(data().nextCustomerId(), name, contact, address, creditLimit);
        data().getCustomers().add(c);
        save();
        return c;
    }

    public void updateCustomer(Customer c, String name, String contact, String address, double creditLimit)
            throws StoreException {
        require(currentUser.canManageCredit() || creditLimit == c.getCreditLimit(), "change credit limits");
        new Customer(c.getId(), name, contact, address, creditLimit); // validate first
        c.setName(name);
        c.setContact(contact);
        c.setAddress(address);
        c.setCreditLimit(creditLimit);
        save();
    }

    public void deleteCustomer(Customer c) throws StoreException {
        require(currentUser.canManageCredit(), "delete customers");
        if (c.getBalance() > 0) {
            throw new StoreException(c.getName() + " still has unpaid utang and cannot be deleted.");
        }
        data().getCustomers().remove(c);
        save();
    }

    public void recordPayment(Customer c, double amount, String note) throws StoreException {
        try {
            c.pay(new Payment(data().nextTransactionId(), LocalDateTime.now(), amount,
                    note == null || note.trim().isEmpty() ? "Payment" : note));
        } catch (IllegalArgumentException e) {
            throw new StoreException(e.getMessage());
        }
        save();
    }

    // ------------------------------------------------------------------ Sales

    public PaymentMethod cashPayment(double amountTendered) {
        return new CashPayment(amountTendered);
    }

    public PaymentMethod creditPayment(Customer customer) {
        return new CreditPayment(customer, data().nextTransactionId());
    }

    /**
     * Completes a sale: checks stock, takes payment (cash or utang),
     * deducts inventory, records the sale and saves.
     */
    public Sale checkout(Cart cart, PaymentMethod method) throws StoreException {
        if (cart.isEmpty()) {
            throw new StoreException("The cart is empty.");
        }
        Map<Integer, Integer> needed = new HashMap<>();
        for (SaleItem item : cart.getItems()) {
            needed.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }
        for (SaleItem item : cart.getItems()) {
            Product p = findProduct(item.getProductId());
            if (p == null) {
                throw new StoreException("\"" + item.getProductName() + "\" was removed from the product list.");
            }
            int qty = needed.get(p.getId());
            if (qty > p.getStock()) {
                throw new InsufficientStockException(p.getName(), p.getStock(), qty);
            }
        }

        Sale sale = new Sale(data().nextSaleId(), LocalDateTime.now(), cart.getItems(), currentUser.getUsername());
        method.process(sale); // may throw PaymentException / CreditLimitExceededException

        for (SaleItem item : sale.getItems()) {
            findProduct(item.getProductId()).deductStock(item.getQuantity());
        }
        data().getSales().add(sale);
        save();
        return sale;
    }

    public List<Sale> getSales() {
        return new ArrayList<>(data().getSales());
    }

    // ---------------------------------------------------------------- Reports

    public SalesReport generateReport(String title, LocalDate from, LocalDate to) throws StoreException {
        require(currentUser.canViewReports(), "view reports");
        return SalesReport.build(title, from, to, data().getSales(), data().getCustomers());
    }

    // ------------------------------------------------------------------ Users

    public List<User> getUsers() {
        return new ArrayList<>(data().getUsers());
    }

    public void addUser(String username, String fullName, String password, String role) throws StoreException {
        require(currentUser.canManageUsers(), "manage user accounts");
        for (User u : data().getUsers()) {
            if (u.getUsername().equalsIgnoreCase(username.trim())) {
                throw new StoreException("The username \"" + username.trim() + "\" is already taken.");
            }
        }
        User user = "Owner".equals(role)
                ? new Owner(username, fullName, password)
                : new Staff(username, fullName, password);
        data().getUsers().add(user);
        save();
    }

    public void resetPassword(User user, String newPassword) throws StoreException {
        require(currentUser.canManageUsers(), "reset passwords");
        user.setPassword(newPassword);
        save();
    }

    public void deleteUser(User user) throws StoreException {
        require(currentUser.canManageUsers(), "delete user accounts");
        if (user == currentUser) {
            throw new StoreException("You cannot delete the account you are logged in with.");
        }
        if (user instanceof Owner) {
            long owners = data().getUsers().stream().filter(u -> u instanceof Owner).count();
            if (owners <= 1) {
                throw new StoreException("There must be at least one Owner account.");
            }
        }
        data().getUsers().remove(user);
        save();
    }
}
