package tindatrack.util;

import java.text.DecimalFormat;

/** Helper for formatting, parsing and rounding peso amounts. */
public final class Money {

    private static String symbol = "₱"; // Peso sign
    private static final DecimalFormat FORMAT = new DecimalFormat("#,##0.00");

    private Money() {
    }

    /** Used when the computer's fonts cannot display the peso sign. */
    public static void useFallbackSymbol() {
        symbol = "PHP ";
    }

    public static String format(double amount) {
        return symbol + FORMAT.format(amount);
    }

    public static String plain(double amount) {
        return FORMAT.format(amount);
    }

    public static double round(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }

    public static double parse(String text) {
        String cleaned = text.replace("₱", "").replace("PHP", "").replace(",", "").trim();
        return Double.parseDouble(cleaned);
    }
}
