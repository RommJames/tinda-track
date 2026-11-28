package tindatrack.report;

import tindatrack.util.Text;
import java.time.LocalDateTime;
import tindatrack.model.CreditTransaction;
import tindatrack.model.Customer;
import tindatrack.model.Sale;
import tindatrack.model.SaleItem;
import tindatrack.util.DateUtil;
import tindatrack.util.Money;

/** Builds plain-text receipts and statements of account. */
public final class ReceiptFormatter {

    private static final int WIDTH = 42;

    private ReceiptFormatter() {
    }

    public static String receipt(Sale sale, String storeName, String storeAddress) {
        StringBuilder sb = new StringBuilder();
        center(sb, storeName.toUpperCase());
        if (!storeAddress.trim().isEmpty()) {
            center(sb, storeAddress);
        }
        sb.append('\n');
        center(sb, "SALES RECEIPT");
        center(sb, "(This is not an official receipt)");
        line(sb);
        row(sb, "Receipt No.", String.format("%06d", sale.getId()));
        row(sb, "Date", sale.getDateTime().format(DateUtil.RECEIPT));
        row(sb, "Cashier", sale.getCashier());
        line(sb);
        for (SaleItem i : sale.getItems()) {
            sb.append(cut(i.getProductName(), WIDTH)).append('\n');
            row(sb, "   " + i.getQuantity() + " x " + Money.plain(i.getUnitPrice()), Money.plain(i.getSubtotal()));
        }
        line(sb);
        row(sb, "Items", String.valueOf(sale.getItemCount()));
        row(sb, "TOTAL", Money.format(sale.getTotal()));
        if (sale.isCredit()) {
            row(sb, "Payment", "UTANG");
            row(sb, "Customer", sale.getCustomerName());
            row(sb, "Utang balance after sale", Money.format(sale.getCustomerBalanceAfter()));
        } else {
            row(sb, "Cash", Money.format(sale.getAmountTendered()));
            row(sb, "Change", Money.format(sale.getChange()));
        }
        line(sb);
        center(sb, "Salamat po! Balik po kayo.");
        return sb.toString();
    }

    public static String statement(Customer c, String storeName, String storeAddress) {
        StringBuilder sb = new StringBuilder();
        String line = Text.repeat("-", 64) + "\n";
        sb.append(storeName.toUpperCase()).append('\n');
        if (!storeAddress.trim().isEmpty()) {
            sb.append(storeAddress).append('\n');
        }
        sb.append("STATEMENT OF ACCOUNT (UTANG)\n");
        sb.append("Printed: ").append(LocalDateTime.now().format(DateUtil.RECEIPT)).append("\n\n");
        sb.append("Customer : ").append(c.getName()).append('\n');
        if (!c.getContact().trim().isEmpty()) {
            sb.append("Contact  : ").append(c.getContact()).append('\n');
        }
        if (!c.getAddress().trim().isEmpty()) {
            sb.append("Address  : ").append(c.getAddress()).append('\n');
        }
        sb.append("Limit    : ").append(c.hasLimit() ? Money.format(c.getCreditLimit()) : "No limit").append('\n');
        sb.append(line);
        sb.append(String.format("%-17s %-8s %-14s %11s %11s%n", "Date", "Type", "Note", "Amount", "Balance"));
        sb.append(line);
        double balance = 0;
        for (CreditTransaction t : c.getLedger()) {
            balance += t.getSignedAmount();
            sb.append(String.format("%-17s %-8s %-14s %11s %11s%n", DateUtil.format(t.getDateTime()), t.getType(),
                    cut(t.getNote(), 14), (t.getSignedAmount() < 0 ? "-" : "") + Money.plain(t.getAmount()),
                    Money.plain(balance)));
        }
        if (c.getLedger().isEmpty()) {
            sb.append("No utang records.\n");
        }
        sb.append(line);
        sb.append(String.format("%-40s%24s%n", "CURRENT BALANCE", Money.format(c.getBalance())));
        if (c.isOverdue()) {
            sb.append("NOTE: No payment received in the last ").append(c.getDaysSinceLastPayment()).append(" days.\n");
        }
        sb.append(line);
        return sb.toString();
    }

    private static void center(StringBuilder sb, String text) {
        text = cut(text, WIDTH);
        int pad = (WIDTH - text.length()) / 2;
        sb.append(Text.repeat(" ", Math.max(0, pad))).append(text).append('\n');
    }

    private static void line(StringBuilder sb) {
        sb.append(Text.repeat("-", WIDTH)).append('\n');
    }

    private static void row(StringBuilder sb, String left, String right) {
        int space = WIDTH - left.length() - right.length();
        if (space < 1) {
            left = cut(left, WIDTH - right.length() - 1);
            space = 1;
        }
        sb.append(left).append(Text.repeat(" ", space)).append(right).append('\n');
    }

    private static String cut(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 1)) + ".";
    }
}
