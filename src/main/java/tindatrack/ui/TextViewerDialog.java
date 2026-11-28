package tindatrack.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Insets;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Shows a receipt, statement or report with Save and Print buttons. */
public class TextViewerDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public TextViewerDialog(Window owner, String title, String text, String suggestedFileName) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(Theme.MONO);
        area.setMargin(new Insets(14, 18, 14, 18));
        area.setCaretPosition(0);

        JButton save = Theme.plainButton("Save as Text File");
        JButton print = Theme.plainButton("Print");
        JButton close = Theme.primaryButton("Close");

        save.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Text files (*.txt)", "txt"));
            chooser.setSelectedFile(new File(suggestedFileName));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();
                if (!file.getName().toLowerCase().endsWith(".txt")) {
                    file = new File(file.getParentFile(), file.getName() + ".txt");
                }
                try {
                    Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
                    Dialogs.info(this, "Saved to:\n" + file.getAbsolutePath());
                } catch (IOException ex) {
                    Dialogs.error(this, "Could not save the file: " + ex.getMessage());
                }
            }
        });
        print.addActionListener(e -> {
            try {
                area.print();
            } catch (PrinterException ex) {
                Dialogs.error(this, "Printing failed: " + ex.getMessage());
            }
        });
        close.addActionListener(e -> dispose());

        getContentPane().add(new JScrollPane(area), BorderLayout.CENTER);
        getContentPane().add(Theme.buttonBar(save, print, close), BorderLayout.SOUTH);
        getRootPane().setDefaultButton(close);
        setSize(560, 640);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, String title, String text, String fileName) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        new TextViewerDialog(owner, title, text, fileName).setVisible(true);
    }
}
