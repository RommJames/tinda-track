package tindatrack.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import tindatrack.util.Money;

/** Colors, fonts and small builders so every screen looks consistent. */
public final class Theme {

    public static final Color PRIMARY = new Color(0x1E6B52);
    public static final Color PRIMARY_DARK = new Color(0x154D3B);
    public static final Color ACCENT = new Color(0xD9822B);
    public static final Color DANGER = new Color(0xB83A2E);
    public static final Color BG = new Color(0xF4F1EA);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xDDD7CB);
    public static final Color TEXT = new Color(0x2B2B2B);
    public static final Color MUTED = new Color(0x6E6A62);
    public static final Color STRIPE = new Color(0xF8F7F3);
    public static final Color LOW_STOCK_BG = new Color(0xF9D9D5);
    public static final Color OVERDUE_BG = new Color(0xFCE6C4);

    public static final Font BASE = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    public static final Font BOLD = BASE.deriveFont(Font.BOLD);
    public static final Font SMALL = BASE.deriveFont(12f);
    public static final Font SECTION = new Font(Font.SANS_SERIF, Font.BOLD, 17);
    public static final Font BIG = new Font(Font.SANS_SERIF, Font.BOLD, 30);
    public static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private Theme() {
    }

    public static void apply() {
        UIManager.put("nimbusSelectionBackground", PRIMARY);
        UIManager.put("nimbusFocus", ACCENT);
        UIManager.put("control", BG);
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // fall back to the default look and feel
        }
        UIManager.getLookAndFeelDefaults().put("defaultFont", BASE);
        UIManager.put("Table.alternateRowColor", STRIPE);
        if (!BASE.canDisplay('₱') || !MONO.canDisplay('₱')) {
            Money.useFallbackSymbol();
        }
    }

    public static JButton button(String text, Color color) {
        JButton b = new JButton(text);
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFont(BOLD);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton primaryButton(String text) {
        return button(text, PRIMARY);
    }

    public static JButton dangerButton(String text) {
        return button(text, DANGER);
    }

    public static JButton plainButton(String text) {
        JButton b = new JButton(text);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** A white rounded panel used as a container on every screen. */
    public static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(CARD);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(12, 12, 12, 12)));
        return p;
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SECTION);
        l.setForeground(PRIMARY_DARK);
        l.setBorder(new EmptyBorder(0, 0, 6, 0));
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SMALL);
        l.setForeground(MUTED);
        return l;
    }

    /** Small stat tile: a caption and a big value. */
    public static JPanel statCard(String caption, JLabel value) {
        JPanel p = card();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel c = muted(caption);
        value.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        value.setForeground(PRIMARY_DARK);
        p.add(c);
        p.add(value);
        return p;
    }

    public static JPanel row(int align, Component... components) {
        JPanel p = new JPanel(new FlowLayout(align, 8, 2));
        p.setOpaque(false);
        for (Component c : components) {
            p.add(c);
        }
        return p;
    }

    public static JPanel buttonBar(Component... components) {
        JPanel p = row(FlowLayout.RIGHT, components);
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        return p;
    }

    /** Builds a two-column form from label/field pairs. */
    public static JPanel form(Object... labelFieldPairs) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(16, 16, 8, 16));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < labelFieldPairs.length; i += 2) {
            g.gridy = i / 2;
            g.gridx = 0;
            g.weightx = 0;
            g.fill = GridBagConstraints.NONE;
            p.add(new JLabel(String.valueOf(labelFieldPairs[i])), g);
            g.gridx = 1;
            g.weightx = 1;
            g.fill = GridBagConstraints.HORIZONTAL;
            p.add((Component) labelFieldPairs[i + 1], g);
        }
        return p;
    }

    public static DocumentListener onChange(Runnable action) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        };
    }
}
