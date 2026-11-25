package com.grandwhiz.spk.ui.component;

import com.grandwhiz.spk.util.NumberFormatUtil;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Renderer kolom numerik rata kanan untuk skor Likert (2 desimal),
 * bobot/SAW/preferensi (4 desimal), dan bilangan bulat.
 */
public class NumericCellRenderer extends DefaultTableCellRenderer {

    public enum Mode {
        SCORE_2,
        DECIMAL_4,
        INTEGER
    }

    private final Mode mode;

    public NumericCellRenderer(Mode mode) {
        this.mode = mode;
        setHorizontalAlignment(SwingConstants.RIGHT);
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        JLabel label = (JLabel) super.getTableCellRendererComponent(
                table, formatValue(value), isSelected, hasFocus, row, column);
        label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 12));
        return label;
    }

    private String formatValue(Object value) {
        if (value == null) {
            return "-";
        }
        if (value instanceof Number num) {
            return switch (mode) {
                case SCORE_2 -> NumberFormatUtil.formatScore(num.doubleValue());
                case DECIMAL_4 -> NumberFormatUtil.formatDecimal4(num.doubleValue());
                case INTEGER -> String.valueOf(num.intValue());
            };
        }
        return value.toString();
    }
}
