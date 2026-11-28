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
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import tindatrack.model.CreditTransaction;
import tindatrack.model.Customer;
import tindatrack.report.ReceiptFormatter;
import tindatrack.service.StoreService;
import tindatrack.util.DateUtil;
import tindatrack.util.Money;

/** Customer list and the utang ledger of the selected customer. */
public class CustomerPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final StoreService service;
    private final JTextField searchField = new JTextField(20);
    private final JCheckBox withBalanceOnly = new JCheckBox("Only with utang");
    private final ReadOnlyTableModel customerModel = new ReadOnlyTableModel(
            new String[]{"ID", "Name", "Contact", "Address", "Credit Limit", "Utang Balance", "Days Since Payment",
                "Status"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class, Double.class,
                Long.class, String.class});
    private final StyledTable customerTable = new StyledTable(customerModel);
    private final List<Customer> shown = new ArrayList<>();

    private final ReadOnlyTableModel ledgerModel = new ReadOnlyTableModel(
            new String[]{"Date", "Type", "Note", "Amount", "Running Balance"},
            new Class<?>[]{String.class, String.class, String.class, Double.class, Double.class});
    private final StyledTable ledgerTable = new StyledTable(ledgerModel);
    private final JLabel ledgerTitle = Theme.sectionTitle("Utang Ledger");
    private final JLabel summary = Theme.muted(" ");

    public CustomerPanel(StoreService service) {
        this.service = service;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        boolean owner = service.getCurrentUser().canManageCredit();
        JButton add = Theme.primaryButton("+ Add Customer");
        JButton edit = Theme.plainButton("Edit");
        JButton delete = Theme.dangerButton("Delete");
        JButton pay = Theme.button("Record Payment", Theme.ACCENT);
        JButton statement = Theme.plainButton("Statement of Account");
        delete.setVisible(owner);
        withBalanceOnly.setOpaque(false);

        JPanel listCard = Theme.card();
        listCard.setLayout(new BorderLayout(8, 8));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.sectionTitle("Customers"), BorderLayout.NORTH);
        top.add(Theme.row(FlowLayout.LEFT, new JLabel("Search:"), searchField, withBalanceOnly), BorderLayout.WEST);
        top.add(Theme.row(FlowLayout.RIGHT, add, edit, delete, pay, statement), BorderLayout.EAST);
        listCard.add(top, BorderLayout.NORTH);
        customerTable.setColumnWidths(40, 180, 120, 120, 100, 110, 120, 90);
        customerTable.setRowColor(row -> {
            Customer c = shown.get(row);
            if (c.isOverdue()) {
                return Theme.OVERDUE_BG;
            }
            return c.hasLimit() && c.getBalance() >= c.getCreditLimit() ? Theme.LOW_STOCK_BG : null;
        });
        listCard.add(new JScrollPane(customerTable), BorderLayout.CENTER);
        listCard.add(summary, BorderLayout.SOUTH);

        JPanel ledgerCard = Theme.card();
        ledgerCard.setLayout(new BorderLayout(8, 8));
        ledgerCard.add(ledgerTitle, BorderLayout.NORTH);
        ledgerTable.setAutoCreateRowSorter(false);
        ledgerTable.setColumnWidths(140, 80, 260, 100, 120);
        ledgerCard.add(new JScrollPane(ledgerTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, listCard, ledgerCard);
        split.setResizeWeight(0.55);
        split.setDividerSize(10);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(Theme.onChange(this::refresh));
        withBalanceOnly.addActionListener(e -> refresh());
        customerTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadLedger();
            }
        });
        customerTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected(false) != null) {
                    openDialog(selected(false));
                }
            }
        });
        add.addActionListener(e -> openDialog(null));
        edit.addActionListener(e -> {
            Customer c = selected(true);
            if (c != null) {
                openDialog(c);
            }
        });
        delete.addActionListener(e -> delete());
        pay.addActionListener(e -> recordPayment());
        statement.addActionListener(e -> {
            Customer c = selected(true);
            if (c != null) {
                TextViewerDialog.show(this, "Statement - " + c.getName(),
                        ReceiptFormatter.statement(c, service.getStoreName(), service.getStoreAddress()),
                        "statement-" + c.getName().replaceAll("\\W+", "_") + ".txt");
            }
        });
        refresh();
    }

    private Customer selected(boolean warn) {
        int row = customerTable.getSelectedModelRow();
        if (row < 0) {
            if (warn) {
                Dialogs.info(this, "Select a customer in the table first.");
            }
            return null;
        }
        return shown.get(row);
    }

    private void openDialog(Customer customer) {
        CustomerDialog dialog = new CustomerDialog(SwingUtilities.getWindowAncestor(this), service, customer);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void delete() {
        Customer c = selected(true);
        if (c != null && Dialogs.confirm(this, "Delete customer \"" + c.getName() + "\"?")) {
            if (Dialogs.attempt(this, () -> service.deleteCustomer(c))) {
                refresh();
            }
        }
    }

    private void recordPayment() {
        Customer c = selected(true);
        if (c == null) {
            return;
        }
        if (c.getBalance() <= 0) {
            Dialogs.info(this, c.getName() + " has no unpaid utang.");
            return;
        }
        JTextField amount = new JTextField(Money.plain(c.getBalance()), 10);
        JTextField note = new JTextField("Payment", 18);
        JLabel balance = new JLabel(Money.format(c.getBalance()));
        balance.setFont(Theme.BOLD);
        JPanel form = Theme.form("Customer:", new JLabel(c.getName()), "Current utang:", balance,
                "Amount paid:", amount, "Note:", note);
        if (JOptionPane.showConfirmDialog(this, form, "Record Utang Payment", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        if (Dialogs.attempt(this, () -> service.recordPayment(c,
                Dialogs.parseAmount(amount.getText(), "Amount paid"), note.getText()))) {
            refresh();
            Dialogs.info(this, "Payment recorded.\nNew balance of " + c.getName() + ": " + Money.format(c.getBalance()));
        }
    }

    private void loadLedger() {
        ledgerModel.setRowCount(0);
        Customer c = selected(false);
        if (c == null) {
            ledgerTitle.setText("Utang Ledger (select a customer above)");
            return;
        }
        ledgerTitle.setText("Utang Ledger: " + c.getName() + "   —   Balance " + Money.format(c.getBalance()));
        double running = 0;
        for (CreditTransaction t : c.getLedger()) {
            running += t.getSignedAmount();
            ledgerModel.addRow(new Object[]{DateUtil.format(t.getDateTime()), t.getType(), t.getNote(),
                t.getSignedAmount(), Money.round(running)});
        }
    }

    @Override
    public void refresh() {
        Customer previous = selected(false);
        shown.clear();
        shown.addAll(service.searchCustomers(searchField.getText(), withBalanceOnly.isSelected()));
        customerModel.setRowCount(0);
        for (Customer c : shown) {
            customerModel.addRow(new Object[]{c.getId(), c.getName(), c.getContact(), c.getAddress(),
                c.hasLimit() ? Money.format(c.getCreditLimit()) : "No limit", c.getBalance(),
                c.getDaysSinceLastPayment(), c.getStatus()});
        }
        if (previous != null) {
            int index = shown.indexOf(previous);
            if (index >= 0) {
                int view = customerTable.convertRowIndexToView(index);
                customerTable.setRowSelectionInterval(view, view);
            }
        }
        if (customerTable.getSelectedRow() < 0 && customerTable.getRowCount() > 0) {
            customerTable.setRowSelectionInterval(0, 0);
        }
        loadLedger();

        int withUtang = 0;
        int overdue = 0;
        for (Customer c : service.getCustomers()) {
            if (c.getBalance() > 0) {
                withUtang++;
            }
            if (c.isOverdue()) {
                overdue++;
            }
        }
        summary.setText("Total outstanding utang: " + Money.format(service.getTotalOutstanding())
                + "   |   Customers with utang: " + withUtang
                + "   |   Overdue (no payment in " + Customer.OVERDUE_DAYS + "+ days, orange): " + overdue);
    }
}
