package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Component;
import java.awt.Dimension;
import java.util.HashMap;
import java.util.Map;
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
 * Utility standarisasi styling JTable dan JScrollPane sesuai palet Putih-Biru WCAG 2.2 AA
 * serta penyelarasan perataan header dengan isi sel (EV-07).
 */
public final class TableStyleUtil {

    private static final String HEADER_ALIGN_KEY = "SPK_HEADER_ALIGNMENTS";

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

        table.setDefaultRenderer(Object.class, new AlternatingTextRenderer(SwingConstants.LEFT));
    }

    /**
     * Menyelaraskan teks sel dan header kolom ke posisi horizontal yang ditentukan (EV-07).
     */
    @SuppressWarnings("unchecked")
    public static void setColumnAlignment(JTable table, int alignment, int... columns) {
        if (table == null || columns == null) {
            return;
        }
        Object existing = table.getClientProperty(HEADER_ALIGN_KEY);
        Map<Integer, Integer> alignMap = (existing instanceof Map<?, ?> m)
                ? (Map<Integer, Integer>) m
                : new HashMap<>();
        for (int col : columns) {
            if (col >= 0 && col < table.getColumnModel().getColumnCount()) {
                TableColumn tc = table.getColumnModel().getColumn(col);
                int modelIdx = tc.getModelIndex();
                alignMap.put(modelIdx, alignment);
                if (!(tc.getCellRenderer() instanceof StatusBadgeRenderer)
                        && !(tc.getCellRenderer() instanceof NumericCellRenderer)) {
                    tc.setCellRenderer(new AlternatingTextRenderer(alignment));
                }
            }
        }
        table.putClientProperty(HEADER_ALIGN_KEY, alignMap);
        if (table.getTableHeader() != null) {
            table.getTableHeader().repaint();
        }
    }

    /**
     * Menyelaraskan header kolom tanpa mengganti cell renderer (misal untuk tombol/spinner/badge kustom).
     */
    @SuppressWarnings("unchecked")
    public static void setHeaderAlignmentOnly(JTable table, int alignment, int... columns) {
        if (table == null || columns == null) {
            return;
        }
        Object existing = table.getClientProperty(HEADER_ALIGN_KEY);
        Map<Integer, Integer> alignMap = (existing instanceof Map<?, ?> m)
                ? (Map<Integer, Integer>) m
                : new HashMap<>();
        for (int col : columns) {
            if (col >= 0 && col < table.getColumnModel().getColumnCount()) {
                alignMap.put(table.getColumnModel().getColumn(col).getModelIndex(), alignment);
            }
        }
        table.putClientProperty(HEADER_ALIGN_KEY, alignMap);
        if (table.getTableHeader() != null) {
            table.getTableHeader().repaint();
        }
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
        private final int alignment;

        private AlternatingTextRenderer(int alignment) {
            this.alignment = alignment;
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(alignment);
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (!isSelected) {
                lbl.setBackground(row % 2 == 0 ? ThemePalette.SURFACE : ThemePalette.SURFACE_SUBTLE);
                lbl.setForeground(ThemePalette.TEXT_PRIMARY);
            }
            return lbl;
        }
    }

    private static final class HeaderRenderer implements TableCellRenderer {
        private final TableCellRenderer delegate;

        private HeaderRenderer(TableCellRenderer delegate) {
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
                    Object prop = table.getClientProperty(HEADER_ALIGN_KEY);
                    if (prop instanceof Map<?, ?> map && map.containsKey(col.getModelIndex())) {
                        align = (Integer) map.get(col.getModelIndex());
                    } else {
                        TableCellRenderer cellRenderer = col.getCellRenderer();
                        if (cellRenderer instanceof StatusBadgeRenderer) {
                            align = SwingConstants.CENTER;
                        } else if (cellRenderer instanceof NumericCellRenderer) {
                            align = SwingConstants.RIGHT;
                        }
                    }
                }
                lbl.setHorizontalAlignment(align);
            }
            return c;
        }
    }
}
