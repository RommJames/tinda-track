package tindatrack.ui;

import javax.swing.table.DefaultTableModel;

/** Table model whose cells cannot be edited and whose columns sort by real type. */
public class ReadOnlyTableModel extends DefaultTableModel {

    private static final long serialVersionUID = 1L;

    private final Class<?>[] types;

    public ReadOnlyTableModel(String[] columns, Class<?>[] types) {
        super(columns, 0);
        this.types = types;
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return types[column];
    }
}
