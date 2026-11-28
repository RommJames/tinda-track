package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import tindatrack.model.User;
import tindatrack.service.StoreService;

/** The first screen: owner or staff logs in. */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final StoreService service;
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);

    public LoginFrame(StoreService service) {
        super("TindaTrack - Login");
        this.service = service;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel brand = new JPanel();
        brand.setBackground(Theme.PRIMARY);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(new EmptyBorder(40, 32, 32, 32));
        brand.setPreferredSize(new Dimension(310, 0));
        JLabel logo = new JLabel("TindaTrack");
        logo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        logo.setForeground(Color.WHITE);
        JLabel tagline = new JLabel("<html>Sari-Sari Store POS<br>&amp; Utang Tracker</html>");
        tagline.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        tagline.setForeground(new Color(0xDDEFE7));
        JLabel store = new JLabel("<html>" + escape(service.getStoreName()) + "</html>");
        store.setFont(Theme.BOLD);
        store.setForeground(new Color(0xF6D8A8));
        JLabel credits = new JLabel("<html>CS203 OOP Project<br>Group: Utang Ina</html>");
        credits.setFont(Theme.SMALL);
        credits.setForeground(new Color(0xB9D6CA));
        brand.add(logo);
        brand.add(Box.createVerticalStrut(8));
        brand.add(tagline);
        brand.add(Box.createVerticalStrut(24));
        brand.add(store);
        brand.add(Box.createVerticalGlue());
        brand.add(credits);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(30, 40, 30, 40));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(4, 0, 4, 0);

        JLabel title = new JLabel("Welcome!");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        title.setForeground(Theme.PRIMARY_DARK);
        JButton login = Theme.primaryButton("Log In");
        login.setPreferredSize(new Dimension(0, 38));
        JLabel hint = Theme.muted("<html>Default accounts: <b>owner</b> / admin123 &nbsp;&nbsp; "
                + "<b>staff</b> / staff123</html>");

        g.gridy = 0;
        form.add(title, g);
        g.gridy = 1;
        form.add(Theme.muted("Log in to open the store."), g);
        g.gridy = 2;
        g.insets = new Insets(16, 0, 2, 0);
        form.add(new JLabel("Username"), g);
        g.gridy = 3;
        g.insets = new Insets(2, 0, 4, 0);
        form.add(usernameField, g);
        g.gridy = 4;
        g.insets = new Insets(8, 0, 2, 0);
        form.add(new JLabel("Password"), g);
        g.gridy = 5;
        g.insets = new Insets(2, 0, 4, 0);
        form.add(passwordField, g);
        g.gridy = 6;
        g.insets = new Insets(16, 0, 8, 0);
        form.add(login, g);
        g.gridy = 7;
        form.add(hint, g);

        login.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(login);

        JPanel root = new JPanel(new BorderLayout());
        root.add(brand, BorderLayout.WEST);
        root.add(form, BorderLayout.CENTER);
        setContentPane(root);
        setSize(780, 450);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (username.isEmpty() || password.isEmpty()) {
            Dialogs.error(this, "Please enter your username and password.");
            return;
        }
        User user = service.login(username, password);
        if (user == null) {
            Dialogs.error(this, "Incorrect username or password.");
            passwordField.setText("");
            passwordField.requestFocusInWindow();
            return;
        }
        dispose();
        new MainFrame(service).setVisible(true);
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
