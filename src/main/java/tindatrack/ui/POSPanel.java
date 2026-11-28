package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import tindatrack.exception.StoreException;
import tindatrack.model.Cart;
import tindatrack.model.Customer;
import tindatrack.model.Product;
import tindatrack.model.Sale;
import tindatrack.model.SaleItem;
import tindatrack.payment.PaymentMethod;
import tindatrack.report.ReceiptFormatter;
import tindatrack.service.StoreService;
import tindatrack.util.Money;

/** Point-of-sale screen: pick products, build the cart, take cash or utang. */
public class POSPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final StoreService service;
    private final Cart cart = new Cart();

    private final JTextField searchField = new JTextField();
    private final ReadOnlyTableModel productModel = new ReadOnlyTableModel(
            new String[]{"Product", "Category", "Price", "Stock"},
            new Class<?>[]{String.class, String.class, Double.class, Integer.class});
    private final StyledTable productTable = new StyledTable(productModel);
    private final List<Product> shownProducts = new ArrayList<>();
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));

    private final ReadOnlyTableModel cartModel = new ReadOnlyTableModel(
            new String[]{"Item", "Price", "Qty", "Subtotal"},
            new Class<?>[]{String.class, Double.class, Integer.class, Double.class});
    private final StyledTable cartTable = new StyledTable(cartModel);
    private final JLabel totalLabel = new JLabel();

    private final JRadioButton cashRadio = new JRadioButton("Cash", true);
    private final JRadioButton utangRadio = new JRadioButton("Utang (Credit)");
    private final JTextField tenderedField = new JTextField(9);
    private final JLabel changeLabel = new JLabel("-");
    private final JComboBox<Customer> customerCombo = new JComboBox<>();
    private final JLabel creditInfoLabel = new JLabel(" ");

    public POSPanel(StoreService service) {
        this.service = service;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildProductSide(), buildCartSide());
        split.setResizeWeight(0.55);
        split.setDividerSize(10);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildProductSide() {
        JPanel p = Theme.card();
        p.setLayout(new BorderLayout(8, 8));

        JPanel top = new JPanel(new BorderLayout(8, 4));
        top.setOpaque(false);
        top.add(Theme.sectionTitle("Products"), BorderLayout.NORTH);
        JPanel search = new JPanel(new BorderLayout(8, 0));
        search.setOpaque(false);
        search.add(new JLabel("Search:"), BorderLayout.WEST);
        search.add(searchField, BorderLayout.CENTER);
        top.add(search, BorderLayout.CENTER);
        top.add(Theme.muted("Tip: type a name and press Enter, or double-click a product to add it."),
                BorderLayout.SOUTH);
        p.add(top, BorderLayout.NORTH);

        productTable.setColumnWidths(240, 120, 80, 60);
        productTable.setRowColor(row -> shownProducts.get(row).isOutOfStock() ? Theme.LOW_STOCK_BG : null);
        p.add(new JScrollPane(productTable), BorderLayout.CENTER);

        JButton add = Theme.primaryButton("Add to Cart");
        ((JSpinner.DefaultEditor) qtySpinner.getEditor()).getTextField().setColumns(3);
        p.add(Theme.row(FlowLayout.RIGHT, new JLabel("Quantity:"), qtySpinner, add), BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(Theme.onChange(this::loadProducts));
        searchField.addActionListener(e -> {
            if (productTable.getRowCount() > 0) {
                if (productTable.getSelectedRow() < 0) {
                    productTable.setRowSelectionInterval(0, 0);
                }
                addSelectedToCart();
            }
        });
        add.addActionListener(e -> addSelectedToCart());
        productTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    addSelectedToCart();
                }
            }
        });
        return p;
    }

    private JPanel buildCartSide() {
        JPanel p = Theme.card();
        p.setLayout(new BorderLayout(8, 8));
        p.add(Theme.sectionTitle("Cart"), BorderLayout.NORTH);
        cartTable.setAutoCreateRowSorter(false);
        cartTable.setColumnWidths(220, 80, 50, 90);
        p.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        JButton remove = Theme.plainButton("Remove Item");
        JButton clear = Theme.plainButton("Clear Cart");
        remove.addActionListener(e -> removeSelected());
        clear.addActionListener(e -> {
            if (!cart.isEmpty() && Dialogs.confirm(this, "Remove all items from the cart?")) {
                cart.clear();
                refreshCart();
            }
        });
        cartTable.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "remove");
        cartTable.getActionMap().put("remove", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                removeSelected();
            }
        });

        JLabel totalCaption = new JLabel("TOTAL");
        totalCaption.setFont(Theme.SECTION);
        totalLabel.setFont(Theme.BIG);
        totalLabel.setForeground(Theme.PRIMARY_DARK);
        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        totalRow.setBorder(new EmptyBorder(6, 8, 6, 8));
        totalRow.add(totalCaption, BorderLayout.WEST);
        totalRow.add(totalLabel, BorderLayout.EAST);

        ButtonGroup group = new ButtonGroup();
        group.add(cashRadio);
        group.add(utangRadio);
        cashRadio.setOpaque(false);
        utangRadio.setOpaque(false);
        cashRadio.addActionListener(e -> updatePaymentMode());
        utangRadio.addActionListener(e -> updatePaymentMode());
        changeLabel.setFont(Theme.BOLD);
        customerCombo.setPreferredSize(new Dimension(260, customerCombo.getPreferredSize().height));
        customerCombo.addActionListener(e -> updateCreditInfo());
        creditInfoLabel.setFont(Theme.SMALL);
        tenderedField.getDocument().addDocumentListener(Theme.onChange(this::updateChange));
        tenderedField.addActionListener(e -> checkout());

        JButton checkout = Theme.primaryButton("CHECKOUT");
        checkout.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        checkout.setPreferredSize(new Dimension(0, 46));
        checkout.addActionListener(e -> checkout());

        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        addLeft(south, Theme.row(FlowLayout.LEFT, remove, clear));
        addLeft(south, totalRow);
        addLeft(south, Theme.row(FlowLayout.LEFT, new JLabel("Payment:"), cashRadio, utangRadio));
        addLeft(south, Theme.row(FlowLayout.LEFT, new JLabel("Cash received:"), tenderedField,
                new JLabel("   Change:"), changeLabel));
        addLeft(south, Theme.row(FlowLayout.LEFT, new JLabel("Customer:"), customerCombo));
        addLeft(south, Theme.row(FlowLayout.LEFT, creditInfoLabel));
        JPanel checkoutRow = new JPanel(new BorderLayout());
        checkoutRow.setOpaque(false);
        checkoutRow.setBorder(new EmptyBorder(8, 0, 0, 0));
        checkoutRow.add(checkout, BorderLayout.CENTER);
        addLeft(south, checkoutRow);
        p.add(south, BorderLayout.SOUTH);
        updatePaymentMode();
        return p;
    }

    private static void addLeft(JPanel box, JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        box.add(c);
    }

    private void loadProducts() {
        shownProducts.clear();
        shownProducts.addAll(service.searchProducts(searchField.getText()));
        productModel.setRowCount(0);
        for (Product p : shownProducts) {
            productModel.addRow(new Object[]{p.getName(), p.getCategory(), p.getPrice(), p.getStock()});
        }
    }

    private void addSelectedToCart() {
        int row = productTable.getSelectedModelRow();
        if (row < 0) {
            Dialogs.info(this, "Select a product first.");
            return;
        }
        Product product = shownProducts.get(row);
        int qty = (Integer) qtySpinner.getValue();
        if (Dialogs.attempt(this, () -> cart.add(product, qty))) {
            qtySpinner.setValue(1);
            refreshCart();
            searchField.requestFocusInWindow();
            searchField.selectAll();
        }
    }

    private void removeSelected() {
        int row = cartTable.getSelectedModelRow();
        if (row < 0) {
            Dialogs.info(this, "Select an item in the cart to remove.");
            return;
        }
        cart.remove(row);
        refreshCart();
    }

    private void refreshCart() {
        cartModel.setRowCount(0);
        for (SaleItem i : cart.getItems()) {
            cartModel.addRow(new Object[]{i.getProductName(), i.getUnitPrice(), i.getQuantity(), i.getSubtotal()});
        }
        totalLabel.setText(Money.format(cart.getTotal()));
        updateChange();
        updateCreditInfo();
    }

    private void updatePaymentMode() {
        boolean cash = cashRadio.isSelected();
        tenderedField.setEnabled(cash);
        customerCombo.setEnabled(!cash);
        updateChange();
        updateCreditInfo();
    }

    private void updateChange() {
        String text = tenderedField.getText().trim();
        if (!cashRadio.isSelected() || text.isEmpty()) {
            changeLabel.setText("-");
            changeLabel.setForeground(Theme.TEXT);
            return;
        }
        try {
            double change = Money.parse(text) - cart.getTotal();
            changeLabel.setText(change >= 0 ? Money.format(change) : "Short by " + Money.format(-change));
            changeLabel.setForeground(change >= 0 ? Theme.PRIMARY : Theme.DANGER);
        } catch (NumberFormatException e) {
            changeLabel.setText("Invalid amount");
            changeLabel.setForeground(Theme.DANGER);
        }
    }

    private void updateCreditInfo() {
        Customer c = (Customer) customerCombo.getSelectedItem();
        if (!utangRadio.isSelected() || c == null) {
            creditInfoLabel.setText(" ");
            return;
        }
        double after = c.getBalance() + cart.getTotal();
        String limit = c.hasLimit() ? Money.format(c.getCreditLimit()) : "No limit";
        creditInfoLabel.setText("Current utang: " + Money.format(c.getBalance()) + "   |   Limit: " + limit
                + "   |   After this sale: " + Money.format(after)
                + (c.isOverdue() ? "   |   OVERDUE" : ""));
        boolean problem = (c.hasLimit() && after > c.getCreditLimit()) || c.isOverdue();
        creditInfoLabel.setForeground(problem ? Theme.DANGER : Theme.MUTED);
    }

    private void checkout() {
        if (cart.isEmpty()) {
            Dialogs.info(this, "The cart is empty. Add products first.");
            return;
        }
        Dialogs.attempt(this, () -> {
            PaymentMethod method;
            if (cashRadio.isSelected()) {
                String text = tenderedField.getText().trim();
                double tendered = text.isEmpty() ? cart.getTotal() : Dialogs.parseAmount(text, "Cash received");
                method = service.cashPayment(tendered);
            } else {
                Customer c = (Customer) customerCombo.getSelectedItem();
                if (c == null) {
                    throw new StoreException("Select the customer who will take this as utang.");
                }
                String warn = c.isOverdue() ? "\n\nNote: " + c.getName() + " has not paid in "
                        + c.getDaysSinceLastPayment() + " days." : "";
                if (!Dialogs.confirm(this, "Charge " + Money.format(cart.getTotal()) + " to the utang of "
                        + c.getName() + "?" + warn)) {
                    return;
                }
                method = service.creditPayment(c);
            }
            Sale sale = service.checkout(cart, method);
            cart.clear();
            tenderedField.setText("");
            refresh();
            TextViewerDialog.show(this, "Receipt #" + sale.getId(),
                    ReceiptFormatter.receipt(sale, service.getStoreName(), service.getStoreAddress()),
                    "receipt-" + sale.getId() + ".txt");
        });
    }

    @Override
    public void refresh() {
        loadProducts();
        Customer selected = (Customer) customerCombo.getSelectedItem();
        customerCombo.removeAllItems();
        for (Customer c : service.getCustomers()) {
            customerCombo.addItem(c);
            if (selected != null && c.getId() == selected.getId()) {
                customerCombo.setSelectedItem(c);
            }
        }
        refreshCart();
    }
}
