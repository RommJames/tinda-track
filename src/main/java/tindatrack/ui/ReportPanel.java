package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.SpinnerDateModel;
import javax.swing.border.EmptyBorder;
import tindatrack.model.Customer;
import tindatrack.model.Sale;
import tindatrack.report.ReceiptFormatter;
import tindatrack.report.SalesReport;
import tindatrack.service.StoreService;
import tindatrack.util.DateUtil;
import tindatrack.util.Money;

/** Daily and monthly sales reports, top sellers and outstanding utang. */
public class ReportPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final StoreService service;
    private final JRadioButton daily = new JRadioButton("Daily", true);
    private final JRadioButton monthly = new JRadioButton("Monthly");
    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final JLabel reportTitle = Theme.sectionTitle(" ");

    private final JLabel totalSales = new JLabel();
    private final JLabel cashSales = new JLabel();
    private final JLabel utangSales = new JLabel();
    private final JLabel paymentsCollected = new JLabel();
    private final JLabel transactions = new JLabel();
    private final JLabel outstanding = new JLabel();

    private final ReadOnlyTableModel salesModel = new ReadOnlyTableModel(
            new String[]{"Receipt #", "Date & Time", "Cashier", "Payment", "Customer", "Items", "Total"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class, Integer.class,
                Double.class});
    private final StyledTable salesTable = new StyledTable(salesModel);
    private final ReadOnlyTableModel topModel = new ReadOnlyTableModel(
            new String[]{"Rank", "Product", "Quantity Sold", "Revenue"},
            new Class<?>[]{Integer.class, String.class, Integer.class, Double.class});
    private final ReadOnlyTableModel utangModel = new ReadOnlyTableModel(
            new String[]{"Customer", "Contact", "Balance", "Days Since Payment", "Status"},
            new Class<?>[]{String.class, String.class, Double.class, Long.class, String.class});

    private SalesReport report;
    private List<Sale> shownSales = java.util.Collections.emptyList();
    private List<Customer> shownUtang = java.util.Collections.emptyList();

    public ReportPanel(StoreService service) {
        this.service = service;
        setLayout(new BorderLayout(0, 10));
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        ButtonGroup group = new ButtonGroup();
        group.add(daily);
        group.add(monthly);
        daily.setOpaque(false);
        monthly.setOpaque(false);
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        JButton generate = Theme.primaryButton("Generate");
        JButton print = Theme.plainButton("Print / Save Report");
        JButton today = Theme.plainButton("Today");

        JPanel controls = Theme.card();
        controls.setLayout(new BorderLayout());
        controls.add(Theme.row(FlowLayout.LEFT, new JLabel("Report type:"), daily, monthly,
                new JLabel("   Date:"), dateSpinner, today, generate), BorderLayout.WEST);
        controls.add(Theme.row(FlowLayout.RIGHT, print), BorderLayout.EAST);

        JPanel stats = new JPanel(new GridLayout(1, 6, 10, 0));
        stats.setOpaque(false);
        stats.add(Theme.statCard("Total Sales", totalSales));
        stats.add(Theme.statCard("Cash Sales", cashSales));
        stats.add(Theme.statCard("Utang Sales", utangSales));
        stats.add(Theme.statCard("Utang Payments Received", paymentsCollected));
        stats.add(Theme.statCard("Transactions", transactions));
        stats.add(Theme.statCard("Total Unpaid Utang (today)", outstanding));

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(controls, BorderLayout.NORTH);
        north.add(reportTitle, BorderLayout.CENTER);
        north.add(stats, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        salesTable.setColumnWidths(70, 140, 90, 80, 160, 60, 100);
        StyledTable topTable = new StyledTable(topModel);
        topTable.setColumnWidths(50, 300, 110, 110);
        StyledTable utangTable = new StyledTable(utangModel);
        utangTable.setRowColor(row -> shownUtang.get(row).isOverdue() ? Theme.OVERDUE_BG : null);
        JTabbedPane inner = new JTabbedPane();
        inner.addTab("Sales Transactions", new JScrollPane(salesTable));
        inner.addTab("Top-Selling Products", new JScrollPane(topTable));
        inner.addTab("Customers With Utang", new JScrollPane(utangTable));
        add(inner, BorderLayout.CENTER);
        add(Theme.muted("Double-click a sale to view its receipt."), BorderLayout.SOUTH);

        generate.addActionListener(e -> refresh());
        daily.addActionListener(e -> refresh());
        monthly.addActionListener(e -> refresh());
        today.addActionListener(e -> {
            dateSpinner.setValue(new Date());
            refresh();
        });
        print.addActionListener(e -> {
            if (report != null) {
                TextViewerDialog.show(this, report.getTitle(),
                        report.toText(service.getStoreName(), service.getStoreAddress()),
                        report.getTitle().replaceAll("\\W+", "_") + ".txt");
            }
        });
        salesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = salesTable.getSelectedModelRow();
                if (e.getClickCount() == 2 && row >= 0) {
                    Sale s = shownSales.get(row);
                    TextViewerDialog.show(ReportPanel.this, "Receipt #" + s.getId(),
                            ReceiptFormatter.receipt(s, service.getStoreName(), service.getStoreAddress()),
                            "receipt-" + s.getId() + ".txt");
                }
            }
        });
        refresh();
    }

    @Override
    public void refresh() {
        LocalDate date = ((Date) dateSpinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate from;
        LocalDate to;
        String title;
        if (daily.isSelected()) {
            from = date;
            to = date;
            title = "Daily Sales Report - " + date.format(DateUtil.LONG_DATE);
        } else {
            from = date.withDayOfMonth(1);
            to = date.withDayOfMonth(date.lengthOfMonth());
            title = "Monthly Sales Report - " + date.format(DateUtil.MONTH);
        }
        Dialogs.attempt(this, () -> {
            report = service.generateReport(title, from, to);
            show(report);
        });
    }

    private void show(SalesReport r) {
        reportTitle.setText(r.getTitle());
        totalSales.setText(Money.format(r.getTotalSales()));
        cashSales.setText(Money.format(r.getCashSales()));
        utangSales.setText(Money.format(r.getCreditSales()));
        paymentsCollected.setText(Money.format(r.getPaymentsCollected()));
        transactions.setText(r.getTransactionCount() + "  (" + r.getItemsSold() + " items)");
        outstanding.setText(Money.format(r.getTotalOutstanding()));

        shownSales = r.getSales();
        salesModel.setRowCount(0);
        for (Sale s : shownSales) {
            salesModel.addRow(new Object[]{s.getId(), DateUtil.format(s.getDateTime()), s.getCashier(),
                s.getPaymentMethod(), s.isCredit() ? s.getCustomerName() : "-", s.getItemCount(), s.getTotal()});
        }
        topModel.setRowCount(0);
        int rank = 1;
        for (SalesReport.ProductSales p : r.getTopSellers()) {
            topModel.addRow(new Object[]{rank++, p.getProductName(), p.getQuantity(), p.getRevenue()});
        }
        shownUtang = r.getOutstanding();
        utangModel.setRowCount(0);
        for (Customer c : shownUtang) {
            utangModel.addRow(new Object[]{c.getName(), c.getContact(), c.getBalance(), c.getDaysSinceLastPayment(),
                c.getStatus()});
        }
    }
}
