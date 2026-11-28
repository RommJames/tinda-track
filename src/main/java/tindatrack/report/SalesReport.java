package tindatrack.report;

import tindatrack.util.Text;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tindatrack.model.CreditTransaction;
import tindatrack.model.Customer;
import tindatrack.model.Payment;
import tindatrack.model.Sale;
import tindatrack.model.SaleItem;
import tindatrack.util.DateUtil;
import tindatrack.util.Money;

/** Sales summary for a date range, plus current outstanding utang. */
public class SalesReport {

    /** Total quantity and revenue for one product within the report period. */
    public static class ProductSales {

        private final String productName;
        private int quantity;
        private double revenue;

        ProductSales(String productName) {
            this.productName = productName;
        }

        void add(int qty, double amount) {
            quantity += qty;
            revenue += amount;
        }

        public String getProductName() {
            return productName;
        }

        public int getQuantity() {
            return quantity;
        }

        public double getRevenue() {
            return Money.round(revenue);
        }
    }

    private final String title;
    private final LocalDate from;
    private final LocalDate to;
    private final List<Sale> sales = new ArrayList<>();
    private final List<ProductSales> topSellers = new ArrayList<>();
    private final List<Customer> outstanding = new ArrayList<>();
    private double totalSales;
    private double cashSales;
    private double creditSales;
    private double paymentsCollected;
    private double totalOutstanding;
    private int itemsSold;
    private final LocalDateTime generatedAt = LocalDateTime.now();

    private SalesReport(String title, LocalDate from, LocalDate to) {
        this.title = title;
        this.from = from;
        this.to = to;
    }

    private boolean inRange(LocalDateTime time) {
        LocalDate d = time.toLocalDate();
        return !d.isBefore(from) && !d.isAfter(to);
    }

    public static SalesReport build(String title, LocalDate from, LocalDate to,
            List<Sale> allSales, List<Customer> customers) {
        SalesReport r = new SalesReport(title, from, to);
        Map<String, ProductSales> byProduct = new LinkedHashMap<>();
        for (Sale s : allSales) {
            if (!r.inRange(s.getDateTime())) {
                continue;
            }
            r.sales.add(s);
            r.totalSales += s.getTotal();
            if (s.isCredit()) {
                r.creditSales += s.getTotal();
            } else {
                r.cashSales += s.getTotal();
            }
            for (SaleItem i : s.getItems()) {
                r.itemsSold += i.getQuantity();
                byProduct.computeIfAbsent(i.getProductName(), ProductSales::new).add(i.getQuantity(), i.getSubtotal());
            }
        }
        r.sales.sort(Comparator.comparing(Sale::getDateTime).reversed());
        r.topSellers.addAll(byProduct.values());
        r.topSellers.sort(Comparator.comparingInt(ProductSales::getQuantity).reversed()
                .thenComparing(Comparator.comparingDouble(ProductSales::getRevenue).reversed()));

        for (Customer c : customers) {
            for (CreditTransaction t : c.getLedger()) {
                if (t instanceof Payment && r.inRange(t.getDateTime())) {
                    r.paymentsCollected += t.getAmount();
                }
            }
            if (c.getBalance() > 0) {
                r.outstanding.add(c);
                r.totalOutstanding += c.getBalance();
            }
        }
        r.outstanding.sort(Comparator.comparingDouble(Customer::getBalance).reversed());
        return r;
    }

    public String getTitle() {
        return title;
    }

    public List<Sale> getSales() {
        return Collections.unmodifiableList(sales);
    }

    public List<ProductSales> getTopSellers() {
        return Collections.unmodifiableList(topSellers);
    }

    public List<Customer> getOutstanding() {
        return Collections.unmodifiableList(outstanding);
    }

    public double getTotalSales() {
        return Money.round(totalSales);
    }

    public double getCashSales() {
        return Money.round(cashSales);
    }

    public double getCreditSales() {
        return Money.round(creditSales);
    }

    public double getPaymentsCollected() {
        return Money.round(paymentsCollected);
    }

    public double getTotalOutstanding() {
        return Money.round(totalOutstanding);
    }

    public int getTransactionCount() {
        return sales.size();
    }

    public int getItemsSold() {
        return itemsSold;
    }

    /** Cash that actually came in: cash sales plus utang payments. */
    public double getCashCollected() {
        return Money.round(cashSales + paymentsCollected);
    }

    /** Plain-text version for printing or saving. */
    public String toText(String storeName, String storeAddress) {
        StringBuilder sb = new StringBuilder();
        String line = Text.repeat("-", 60) + "\n";
        sb.append(storeName.toUpperCase()).append('\n');
        if (!storeAddress.trim().isEmpty()) {
            sb.append(storeAddress).append('\n');
        }
        sb.append(title).append('\n');
        sb.append("Period: ").append(from.format(DateUtil.LONG_DATE));
        if (!from.equals(to)) {
            sb.append(" to ").append(to.format(DateUtil.LONG_DATE));
        }
        sb.append("\nGenerated: ").append(generatedAt.format(DateUtil.RECEIPT)).append('\n').append(line);
        sb.append(String.format("%-36s%24s%n", "Number of transactions", getTransactionCount()));
        sb.append(String.format("%-36s%24s%n", "Items sold", itemsSold));
        sb.append(String.format("%-36s%24s%n", "Total sales", Money.format(getTotalSales())));
        sb.append(String.format("%-36s%24s%n", "   Cash sales", Money.format(getCashSales())));
        sb.append(String.format("%-36s%24s%n", "   Utang (credit) sales", Money.format(getCreditSales())));
        sb.append(String.format("%-36s%24s%n", "Utang payments collected", Money.format(getPaymentsCollected())));
        sb.append(String.format("%-36s%24s%n", "Total cash collected", Money.format(getCashCollected())));
        sb.append(line).append("TOP-SELLING PRODUCTS\n");
        int rank = 1;
        for (ProductSales p : topSellers) {
            if (rank > 10) {
                break;
            }
            sb.append(String.format("%2d. %-34s %5d pcs %13s%n", rank++, cut(p.getProductName(), 34),
                    p.getQuantity(), Money.format(p.getRevenue())));
        }
        if (topSellers.isEmpty()) {
            sb.append("   No sales in this period.\n");
        }
        sb.append(line).append("OUTSTANDING UTANG (as of today)\n");
        for (Customer c : outstanding) {
            sb.append(String.format("   %-30s %10s %14s%n", cut(c.getName(), 30), c.getStatus(),
                    Money.format(c.getBalance())));
        }
        sb.append(String.format("%-36s%24s%n", "Total outstanding utang", Money.format(getTotalOutstanding())));
        sb.append(line);
        return sb.toString();
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + ".";
    }
}
