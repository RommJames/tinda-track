package tindatrack.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.function.IntFunction;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import tindatrack.util.Money;

/**
 * JTable with striped rows, peso formatting for Double columns,
 * and optional row highlighting (e.g. low stock in red).
 */
public class StyledTable extends JTable {

    private static final long serialVersionUID = 1L;

    private IntFunction<Color> rowColor = modelRow -> null;

    public StyledTable(TableModel model) {
        super(model);
        setRowHeight(28);
        setAutoCreateRowSorter(true);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 1));
        getTableHeader().setFont(Theme.BOLD);
        getTableHeader().setReorderingAllowed(false);
        setDefaultRenderer(Double.class, new MoneyRenderer());
    }

    /** Function from model row index to a background color (or null for default). */
    public void setRowColor(IntFunction<Color> rowColor) {
        this.rowColor = rowColor;
    }

    /** Selected row converted to the model index (works while sorted), or -1. */
    public int getSelectedModelRow() {
        int view = getSelectedRow();
        return view < 0 ? -1 : convertRowIndexToModel(view);
    }

    public void setColumnWidths(int... widths) {
        for (int i = 0; i < widths.length && i < getColumnCount(); i++) {
            getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    @Override
    public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
        Component c = super.prepareRenderer(renderer, row, column);
        if (!isRowSelected(row)) {
            Color custom = rowColor.apply(convertRowIndexToModel(row));
            c.setBackground(custom != null ? custom : (row % 2 == 0 ? Color.WHITE : Theme.STRIPE));
            c.setForeground(Theme.TEXT);
        }
        return c;
    }

    /** Shows Double values as pesos, right aligned. */
    private static class MoneyRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        MoneyRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        protected void setValue(Object value) {
            setText(value instanceof Number ? Money.format(((Number) value).doubleValue()) : String.valueOf(value));
        }
    }
}
