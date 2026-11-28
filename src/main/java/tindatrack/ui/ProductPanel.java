package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import tindatrack.model.Product;
import tindatrack.service.StoreService;
import tindatrack.util.Money;

/** Owner screen for adding, editing, restocking and deleting products. */
public class ProductPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final StoreService service;
    private final JTextField searchField = new JTextField(22);
    private final JCheckBox lowOnly = new JCheckBox("Show low stock only");
    private final ReadOnlyTableModel model = new ReadOnlyTableModel(
            new String[]{"ID", "Product", "Category", "Price", "Stock", "Reorder At", "Status"},
            new Class<?>[]{Integer.class, String.class, String.class, Double.class, Integer.class, Integer.class,
                String.class});
    private final StyledTable table = new StyledTable(model);
    private final List<Product> shown = new ArrayList<>();
    private final JLabel summary = Theme.muted(" ");

    public ProductPanel(StoreService service) {
        this.service = service;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(8, 8));

        JButton add = Theme.primaryButton("+ Add Product");
        JButton edit = Theme.plainButton("Edit");
        JButton restock = Theme.button("Restock", Theme.ACCENT);
        JButton delete = Theme.dangerButton("Delete");
        lowOnly.setOpaque(false);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.sectionTitle("Products & Inventory"), BorderLayout.NORTH);
        top.add(Theme.row(FlowLayout.LEFT, new JLabel("Search:"), searchField, lowOnly), BorderLayout.WEST);
        top.add(Theme.row(FlowLayout.RIGHT, add, edit, restock, delete), BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        table.setColumnWidths(40, 260, 130, 80, 60, 80, 110);
        table.setRowColor(row -> shown.get(row).isLowStock() ? Theme.LOW_STOCK_BG : null);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        card.add(summary, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(Theme.onChange(this::refresh));
        lowOnly.addActionListener(e -> refresh());
        add.addActionListener(e -> openDialog(null));
        edit.addActionListener(e -> {
            Product p = selected();
            if (p != null) {
                openDialog(p);
            }
        });
        restock.addActionListener(e -> restock());
        delete.addActionListener(e -> delete());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected() != null) {
                    openDialog(selected());
                }
            }
        });
        refresh();
    }

    private Product selected() {
        int row = table.getSelectedModelRow();
        if (row < 0) {
            Dialogs.info(this, "Select a product in the table first.");
            return null;
        }
        return shown.get(row);
    }

    private void openDialog(Product product) {
        ProductDialog dialog = new ProductDialog(SwingUtilities.getWindowAncestor(this), service, product);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void restock() {
        Product p = selected();
        if (p == null) {
            return;
        }
        String input = JOptionPane.showInputDialog(this,
                "How many \"" + p.getName() + "\" arrived?\nCurrent stock: " + p.getStock(),
                "Restock", JOptionPane.QUESTION_MESSAGE);
        if (input == null || input.trim().isEmpty()) {
            return;
        }
        if (Dialogs.attempt(this, () -> service.restock(p, Dialogs.parseWholeNumber(input, "Quantity")))) {
            refresh();
            Dialogs.info(this, p.getName() + " now has " + p.getStock() + " in stock.");
        }
    }

    private void delete() {
        Product p = selected();
        if (p != null && Dialogs.confirm(this, "Delete \"" + p.getName() + "\"?\n"
                + "Past sales and receipts will still show this item.")) {
            if (Dialogs.attempt(this, () -> service.deleteProduct(p))) {
                refresh();
            }
        }
    }

    @Override
    public void refresh() {
        shown.clear();
        for (Product p : service.searchProducts(searchField.getText())) {
            if (!lowOnly.isSelected() || p.isLowStock()) {
                shown.add(p);
            }
        }
        model.setRowCount(0);
        for (Product p : shown) {
            model.addRow(new Object[]{p.getId(), p.getName(), p.getCategory(), p.getPrice(), p.getStock(),
                p.getReorderLevel(), p.getStockStatus()});
        }
        List<Product> all = service.getProducts();
        double value = 0;
        int low = 0;
        for (Product p : all) {
            value += p.getPrice() * p.getStock();
            if (p.isLowStock()) {
                low++;
            }
        }
        summary.setText(all.size() + " products   |   " + low + " low on stock (highlighted in red)   |   "
                + "Inventory value at selling price: " + Money.format(value));
    }
}
