package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JTextField;
import tindatrack.model.Product;
import tindatrack.service.StoreService;
import tindatrack.util.Money;

/** Form for adding a new product or editing an existing one. */
public class ProductDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private boolean saved;

    public ProductDialog(Window owner, StoreService service, Product product) {
        super(owner, product == null ? "Add Product" : "Edit Product", ModalityType.APPLICATION_MODAL);

        JTextField name = new JTextField(24);
        JComboBox<String> category = new JComboBox<>(service.getCategories().toArray(new String[0]));
        category.setEditable(true);
        JTextField price = new JTextField(10);
        JTextField stock = new JTextField(10);
        JTextField reorder = new JTextField("5", 10);

        if (product != null) {
            name.setText(product.getName());
            category.setSelectedItem(product.getCategory());
            price.setText(Money.plain(product.getPrice()));
            stock.setText(String.valueOf(product.getStock()));
            reorder.setText(String.valueOf(product.getReorderLevel()));
        } else {
            category.setSelectedItem("");
            stock.setText("0");
        }

        JButton save = Theme.primaryButton("Save");
        JButton cancel = Theme.plainButton("Cancel");
        save.addActionListener(e -> Dialogs.attempt(this, () -> {
            String n = name.getText();
            String c = String.valueOf(category.getEditor().getItem());
            double pr = Dialogs.parseAmount(price.getText(), "Price");
            int st = Dialogs.parseWholeNumber(stock.getText(), "Stock");
            int ro = Dialogs.parseWholeNumber(reorder.getText(), "Reorder level");
            if (product == null) {
                service.addProduct(n, c, pr, st, ro);
            } else {
                service.updateProduct(product, n, c, pr, st, ro);
            }
            saved = true;
            dispose();
        }));
        cancel.addActionListener(e -> dispose());

        getContentPane().add(Theme.form(
                "Product name:", name,
                "Category:", category,
                "Selling price:", price,
                "Stock on hand:", stock,
                "Alert when stock is at or below:", reorder), BorderLayout.CENTER);
        getContentPane().add(Theme.buttonBar(cancel, save), BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public boolean isSaved() {
        return saved;
    }
}
