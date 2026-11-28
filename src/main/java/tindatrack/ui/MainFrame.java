package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;
import tindatrack.model.Product;
import tindatrack.model.User;
import tindatrack.service.StoreService;

/** Main window. Tabs shown depend on the logged-in user's role. */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final StoreService service;
    private final JLabel storeNameLabel = new JLabel();
    private final JLabel storeAddressLabel = new JLabel();
    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(StoreService service) {
        super("TindaTrack - Sari-Sari Store POS & Utang Tracker");
        this.service = service;
        User user = service.getCurrentUser();

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(buildHeader(user), BorderLayout.NORTH);

        tabs.setFont(Theme.BOLD);
        tabs.addTab("Point of Sale", new POSPanel(service));
        if (user.canManageProducts()) {
            tabs.addTab("Products & Inventory", new ProductPanel(service));
        }
        tabs.addTab("Customers & Utang", new CustomerPanel(service));
        if (user.canViewReports()) {
            tabs.addTab("Reports", new ReportPanel(service));
        }
        if (user.canManageUsers()) {
            tabs.addTab("Admin", new AdminPanel(service, this::refreshHeader));
        }
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() instanceof Refreshable) {
                ((Refreshable) tabs.getSelectedComponent()).refresh();
            }
        });
        root.add(tabs, BorderLayout.CENTER);

        JLabel status = Theme.muted("Data is saved automatically on this computer: " + service.getDataFileLocation());
        status.setBorder(new EmptyBorder(4, 12, 6, 12));
        root.add(status, BorderLayout.SOUTH);
        setContentPane(root);
        refreshHeader();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (Dialogs.confirm(MainFrame.this, "Exit TindaTrack?")) {
                    System.exit(0);
                }
            }

            @Override
            public void windowOpened(WindowEvent e) {
                showLowStockAlert();
            }
        });
        setSize(1260, 790);
        setMinimumSize(new Dimension(1060, 680));
        setLocationRelativeTo(null);
    }

    private JPanel buildHeader(User user) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PRIMARY);
        header.setBorder(new EmptyBorder(10, 18, 10, 14));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        storeNameLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 21));
        storeNameLabel.setForeground(Color.WHITE);
        storeAddressLabel.setFont(Theme.SMALL);
        storeAddressLabel.setForeground(new Color(0xCFE6DC));
        left.add(storeNameLabel);
        left.add(storeAddressLabel);

        JLabel userLabel = new JLabel(user.getFullName() + "  •  " + user.getRole());
        userLabel.setForeground(Color.WHITE);
        userLabel.setFont(Theme.BOLD);
        JButton changePassword = Theme.plainButton("Change Password");
        JButton logout = Theme.button("Log Out", Theme.ACCENT);
        changePassword.addActionListener(e -> changePassword());
        logout.addActionListener(e -> logout());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);
        right.add(userLabel);
        right.add(changePassword);
        right.add(logout);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void refreshHeader() {
        storeNameLabel.setText(service.getStoreName());
        String address = service.getStoreAddress();
        storeAddressLabel.setText(address.trim().isEmpty() ? "Sari-Sari Store POS & Utang Tracker" : address);
    }

    private void showLowStockAlert() {
        if (!service.getCurrentUser().canManageProducts()) {
            return;
        }
        List<Product> low = service.getLowStockProducts();
        if (low.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder("These items need restocking:\n\n");
        int shown = 0;
        for (Product p : low) {
            if (shown++ == 12) {
                sb.append("...and ").append(low.size() - 12).append(" more.\n");
                break;
            }
            sb.append("• ").append(p.getName()).append(" - ")
                    .append(p.isOutOfStock() ? "OUT OF STOCK" : p.getStock() + " left").append('\n');
        }
        sb.append("\nGo to Products & Inventory to restock.");
        Dialogs.warning(this, "Low Stock Alert", sb.toString());
    }

    private void changePassword() {
        JPasswordField current = new JPasswordField(16);
        JPasswordField newPw = new JPasswordField(16);
        JPasswordField confirm = new JPasswordField(16);
        JPanel form = Theme.form("Current password:", current, "New password:", newPw, "Confirm new password:", confirm);
        if (JOptionPane.showConfirmDialog(this, form, "Change Password", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        Dialogs.attempt(this, () -> {
            String a = new String(newPw.getPassword());
            if (!a.equals(new String(confirm.getPassword()))) {
                throw new IllegalArgumentException("The new passwords do not match.");
            }
            service.changeOwnPassword(new String(current.getPassword()), a);
            Dialogs.info(this, "Password changed.");
        });
    }

    private void logout() {
        if (Dialogs.confirm(this, "Log out of TindaTrack?")) {
            service.logout();
            dispose();
            new LoginFrame(service).setVisible(true);
        }
    }
}
