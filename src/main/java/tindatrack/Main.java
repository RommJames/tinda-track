package tindatrack;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import tindatrack.data.DataStore;
import tindatrack.service.StoreService;
import tindatrack.ui.LoginFrame;
import tindatrack.ui.Theme;

/**
 * TindaTrack: A Sari-Sari Store POS and Utang Tracker.
 * CS203 - Object Oriented Programming Project | Group: Utang Ina
 *
 * Entry point. Loads the local data file, then shows the login window.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.apply();
            DataStore store = new DataStore();
            try {
                store.load();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null,
                        "Could not load the store data file:\n" + ex.getMessage()
                        + "\n\nA backup copy is kept as data/tindatrack.dat.bak."
                        + "\nTo start fresh, rename or delete the 'data' folder.",
                        "TindaTrack", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
                return;
            }
            new LoginFrame(new StoreService(store)).setVisible(true);
        });
    }
}
