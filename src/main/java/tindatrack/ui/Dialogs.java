package tindatrack.ui;

import java.awt.Component;
import javax.swing.JOptionPane;
import tindatrack.exception.StoreException;
import tindatrack.util.Money;

/** Message boxes, input parsing and one place to handle errors from the service layer. */
public final class Dialogs {

    /** An action that may fail with a business-rule error. */
    @FunctionalInterface
    public interface UiAction {
        void run() throws Exception;
    }

    private Dialogs() {
    }

    /** Runs the action and shows a friendly message if it fails. Returns true on success. */
    public static boolean attempt(Component parent, UiAction action) {
        try {
            action.run();
            return true;
        } catch (StoreException | IllegalArgumentException ex) {
            error(parent, ex.getMessage());
        } catch (Exception ex) {
            ex.printStackTrace();
            error(parent, "Something went wrong: " + ex.getMessage());
        }
        return false;
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "TindaTrack", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "TindaTrack", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warning(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "TindaTrack",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static double parseAmount(String text, String fieldName) {
        try {
            return Money.parse(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid amount (example: 25.50).");
        }
    }

    public static int parseWholeNumber(String text, String fieldName) {
        try {
            return Integer.parseInt(text.replace(",", "").trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
    }
}
