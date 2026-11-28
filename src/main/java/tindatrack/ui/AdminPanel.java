package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import tindatrack.model.User;
import tindatrack.service.StoreService;

/** Owner-only screen: store details and user accounts. */
public class AdminPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final StoreService service;
    private final Runnable onStoreInfoChanged;
    private final JTextField storeName = new JTextField(30);
    private final JTextField storeAddress = new JTextField(30);
    private final ReadOnlyTableModel userModel = new ReadOnlyTableModel(
            new String[]{"Username", "Full Name", "Role", "Can Do"},
            new Class<?>[]{String.class, String.class, String.class, String.class});
    private final StyledTable userTable = new StyledTable(userModel);
    private final List<User> shown = new ArrayList<>();

    public AdminPanel(StoreService service, Runnable onStoreInfoChanged) {
        this.service = service;
        this.onStoreInfoChanged = onStoreInfoChanged;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel storeCard = Theme.card();
        storeCard.setLayout(new BorderLayout());
        storeCard.add(Theme.sectionTitle("Store Details (shown on receipts)"), BorderLayout.NORTH);
        JButton saveStore = Theme.primaryButton("Save Store Details");
        storeCard.add(Theme.form("Store name:", storeName, "Address:", storeAddress), BorderLayout.WEST);
        storeCard.add(Theme.row(FlowLayout.LEFT, saveStore), BorderLayout.SOUTH);
        saveStore.addActionListener(e -> {
            if (Dialogs.attempt(this, () -> service.updateStoreInfo(storeName.getText(), storeAddress.getText()))) {
                onStoreInfoChanged.run();
                Dialogs.info(this, "Store details saved.");
            }
        });

        JPanel usersCard = Theme.card();
        usersCard.setLayout(new BorderLayout(8, 8));
        JButton add = Theme.primaryButton("+ Add User");
        JButton reset = Theme.plainButton("Reset Password");
        JButton delete = Theme.dangerButton("Delete User");
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.sectionTitle("User Accounts"), BorderLayout.WEST);
        top.add(Theme.row(FlowLayout.RIGHT, add, reset, delete), BorderLayout.EAST);
        usersCard.add(top, BorderLayout.NORTH);
        userTable.setColumnWidths(120, 200, 80, 500);
        usersCard.add(new JScrollPane(userTable), BorderLayout.CENTER);
        usersCard.add(Theme.muted("Owner: everything.   Staff: sell, add customers and record utang payments only."),
                BorderLayout.SOUTH);

        add.addActionListener(e -> addUser());
        reset.addActionListener(e -> resetPassword());
        delete.addActionListener(e -> deleteUser());

        add(storeCard, BorderLayout.NORTH);
        add(usersCard, BorderLayout.CENTER);
        refresh();
    }

    private User selected() {
        int row = userTable.getSelectedModelRow();
        if (row < 0) {
            Dialogs.info(this, "Select a user first.");
            return null;
        }
        return shown.get(row);
    }

    private void addUser() {
        JTextField username = new JTextField(16);
        JTextField fullName = new JTextField(16);
        JPasswordField password = new JPasswordField(16);
        JComboBox<String> role = new JComboBox<>(new String[]{"Staff", "Owner"});
        JPanel form = Theme.form("Username:", username, "Full name:", fullName, "Password:", password, "Role:", role);
        if (JOptionPane.showConfirmDialog(this, form, "Add User", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (Dialogs.attempt(this, () -> service.addUser(username.getText(), fullName.getText(),
                    new String(password.getPassword()), (String) role.getSelectedItem()))) {
                refresh();
            }
        }
    }

    private void resetPassword() {
        User u = selected();
        if (u == null) {
            return;
        }
        JPasswordField password = new JPasswordField(16);
        JPanel form = Theme.form("New password for " + u.getUsername() + ":", password);
        if (JOptionPane.showConfirmDialog(this, form, "Reset Password", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (Dialogs.attempt(this, () -> service.resetPassword(u, new String(password.getPassword())))) {
                Dialogs.info(this, "Password updated for " + u.getUsername() + ".");
            }
        }
    }

    private void deleteUser() {
        User u = selected();
        if (u != null && Dialogs.confirm(this, "Delete the account \"" + u.getUsername() + "\"?")) {
            if (Dialogs.attempt(this, () -> service.deleteUser(u))) {
                refresh();
            }
        }
    }

    @Override
    public void refresh() {
        storeName.setText(service.getStoreName());
        storeAddress.setText(service.getStoreAddress());
        shown.clear();
        shown.addAll(service.getUsers());
        userModel.setRowCount(0);
        for (User u : shown) {
            String rights = u.canManageUsers() ? "Sell, products & inventory, customers, credit limits, reports, users"
                    : "Sell, add customers, record utang payments";
            userModel.addRow(new Object[]{u.getUsername(), u.getFullName(), u.getRole(), rights});
        }
    }
}
