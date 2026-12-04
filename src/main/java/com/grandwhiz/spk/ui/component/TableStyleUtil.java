package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

/**
 * Utility standarisasi styling JTable dan JScrollPane sesuai palet Putih-Biru WCAG 2.2 AA.
 */
public final class TableStyleUtil {

    private TableStyleUtil() {
    }

    public static void applyDefaultStyle(JTable table) {
        table.setRowHeight(36);
        table.setFillsViewportHeight(true);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(ThemePalette.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(ThemePalette.SURFACE);
        table.setForeground(ThemePalette.TEXT_PRIMARY);
        table.setSelectionBackground(ThemePalette.BLUE_SUBTLE_BG);
        table.setSelectionForeground(ThemePalette.ACCENT_NAVY);
        table.getTableHeader().setReorderingAllowed(false);

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 38));
        header.putClientProperty(FlatClientProperties.STYLE,
                "background:#F8FAFC;foreground:#0F172A;font:bold 12;bottomSeparatorColor:#CBD5E1");
        header.setDefaultRenderer(new HeaderRenderer(header.getDefaultRenderer()));

        table.setDefaultRenderer(Object.class, new AlternatingTextRenderer());
    }

    public static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setMinimumSize(new Dimension(0, 80));
        scrollPane.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));
        scrollPane.getViewport().setBackground(ThemePalette.SURFACE);
        scrollPane.getVerticalScrollBar().putClientProperty(
                FlatClientProperties.STYLE, "trackArc:999;thumbArc:999;width:8");
        scrollPane.getHorizontalScrollBar().putClientProperty(
                FlatClientProperties.STYLE, "trackArc:999;thumbArc:999;width:8");
    }

    private static final class AlternatingTextRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (!isSelected) {
                lbl.setBackground(row % 2 == 0 ? ThemePalette.SURFACE : ThemePalette.SURFACE_SUBTLE);
                lbl.setForeground(ThemePalette.TEXT_PRIMARY);
            }
            return lbl;
        }
    }

    private static final class HeaderRenderer implements javax.swing.table.TableCellRenderer {
        private final javax.swing.table.TableCellRenderer delegate;

        private HeaderRenderer(javax.swing.table.TableCellRenderer delegate) {
            this.delegate = delegate;
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = delegate.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (c instanceof JLabel lbl) {
                lbl.setBackground(ThemePalette.SURFACE_SUBTLE);
                lbl.setForeground(ThemePalette.TEXT_PRIMARY);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, ThemePalette.BORDER_STRONG),
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                int align = SwingConstants.LEFT;
                if (table != null && column >= 0 && column < table.getColumnModel().getColumnCount()) {
                    TableColumn col = table.getColumnModel().getColumn(column);
                    TableCellRenderer cellRenderer = col.getCellRenderer();
                    if (cellRenderer instanceof StatusBadgeRenderer) {
                        align = SwingConstants.CENTER;
                    } else if (cellRenderer instanceof NumericCellRenderer) {
                        align = SwingConstants.RIGHT;
                    }
                }
                lbl.setHorizontalAlignment(align);
            }
            return c;
        }
    }
}
