package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JTextField;
import tindatrack.model.Customer;
import tindatrack.service.StoreService;
import tindatrack.util.Money;

/** Form for adding or editing a customer. Only the owner can change credit limits. */
public class CustomerDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private boolean saved;

    public CustomerDialog(Window owner, StoreService service, Customer customer) {
        super(owner, customer == null ? "Add Customer" : "Edit Customer", ModalityType.APPLICATION_MODAL);

        JTextField name = new JTextField(24);
        JTextField contact = new JTextField(24);
        JTextField address = new JTextField(24);
        JTextField limit = new JTextField(10);
        if (customer != null) {
            name.setText(customer.getName());
            contact.setText(customer.getContact());
            address.setText(customer.getAddress());
            limit.setText(Money.plain(customer.getCreditLimit()));
        } else {
            limit.setText(Money.plain(Customer.DEFAULT_CREDIT_LIMIT));
        }
        boolean canSetLimit = service.getCurrentUser().canManageCredit();
        limit.setEnabled(canSetLimit);
        limit.setToolTipText(canSetLimit ? "0 means no limit" : "Only the owner can change credit limits");

        JButton save = Theme.primaryButton("Save");
        JButton cancel = Theme.plainButton("Cancel");
        save.addActionListener(e -> Dialogs.attempt(this, () -> {
            double lim = Dialogs.parseAmount(limit.getText(), "Credit limit");
            if (customer == null) {
                service.addCustomer(name.getText(), contact.getText(), address.getText(), lim);
            } else {
                service.updateCustomer(customer, name.getText(), contact.getText(), address.getText(), lim);
            }
            saved = true;
            dispose();
        }));
        cancel.addActionListener(e -> dispose());

        getContentPane().add(Theme.form(
                "Name:", name,
                "Contact number:", contact,
                "Address / Purok:", address,
                "Credit limit (0 = no limit):", limit), BorderLayout.CENTER);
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
