package com.grandwhiz.spk.ui.component;

import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

/**
 * Utilitas penataan lebar kolom, perataan isi, dan header JTable bergaya whizps-dss.
 */
public final class TableStyleUtil {

    private TableStyleUtil() {
    }

    public static void setColumnWidths(JTable table, int[] columnIndices, int[] widths) {
        if (columnIndices.length != widths.length) {
            throw new IllegalArgumentException("Panjang columnIndices dan widths harus sama");
        }

        TableColumnModel columnModel = table.getColumnModel();
        for (int i = 0; i < columnIndices.length; i++) {
            TableColumn column = columnModel.getColumn(columnIndices[i]);
            int width = widths[i];
            column.setPreferredWidth(width);
            column.setMaxWidth(width);
            column.setMinWidth(width);
        }
    }

    public static void setColumnAlignment(JTable table, int[] indices, int alignment) {
        TableColumnModel columnModel = table.getColumnModel();
        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer();
        cellRenderer.setHorizontalAlignment(alignment);
        for (int index : indices) {
            columnModel.getColumn(index).setCellRenderer(cellRenderer);
        }
    }

    public static void setHeaderAlignment(JTable table, int[] columnIndices, int[] alignments, int defaultAlignment) {
        if (columnIndices.length != alignments.length) {
            throw new IllegalArgumentException("Panjang columnIndices dan alignments harus sama");
        }

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component component = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                if (component instanceof JLabel label) {
                    int alignment = defaultAlignment;
                    for (int i = 0; i < columnIndices.length; i++) {
                        if (column == columnIndices[i]) {
                            alignment = alignments[i];
                            break;
                        }
                    }
                    label.setHorizontalAlignment(alignment);
                    Border border = BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Table.gridColor"));
                    label.setBorder(border);
                }
                return component;
            }
        };

        TableColumnModel columnModel = table.getColumnModel();
        for (int i = 0; i < columnModel.getColumnCount(); i++) {
            columnModel.getColumn(i).setHeaderRenderer(headerRenderer);
        }
        table.setShowGrid(false);
    }
}
