package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.TableCellRenderer;

/**
 * Renderer badge status pada JTable menggunakan palet Putih-Biru-Netral + teks eksplisit (WCAG 1.4.1).
 */
public class StatusBadgeRenderer extends JPanel implements TableCellRenderer {

    private final JLabel badge = new JLabel();

    public StatusBadgeRenderer() {
        setLayout(new GridBagLayout());
        setOpaque(true);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setOpaque(true);
        add(badge);
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        String text = value == null ? "-" : value.toString().trim();
        badge.setText(text);

        if (isSelected) {
            setBackground(table.getSelectionBackground());
        } else {
            setBackground(row % 2 == 0 ? ThemePalette.SURFACE : ThemePalette.SURFACE_SUBTLE);
        }

        Color bg;
        Color fg;
        Color borderColor;
        String norm = text.toUpperCase();
        if (norm.startsWith("NAIK")) {
            bg = ThemePalette.ACCENT_NAVY;
            fg = Color.WHITE;
            borderColor = ThemePalette.ACCENT_NAVY;
        } else if (norm.startsWith("TURUN")) {
            bg = ThemePalette.SURFACE;
            fg = ThemePalette.TEXT_PRIMARY;
            borderColor = ThemePalette.BORDER_PRIORITY;
        } else {
            switch (norm) {
                case "FINAL", "AKTIF", "LENGKAP", "VALID" -> {
                    bg = ThemePalette.ACCENT_NAVY;
                    fg = Color.WHITE;
                    borderColor = ThemePalette.ACCENT_NAVY;
                }
                case "BENEFIT", "ADMIN", "DRAFT" -> {
                    bg = ThemePalette.BLUE_SOFT_BG;
                    fg = ThemePalette.ACCENT_NAVY;
                    borderColor = ThemePalette.BLUE_SOFT_BG;
                }
                case "COST" -> {
                    bg = ThemePalette.SURFACE_SUBTLE;
                    fg = ThemePalette.ACCENT_NAVY;
                    borderColor = ThemePalette.BORDER_PRIORITY;
                }
                case "MANAJER", "MANAGER", "TETAP" -> {
                    bg = ThemePalette.SURFACE_NEUTRAL;
                    fg = ThemePalette.TEXT_PRIMARY;
                    borderColor = ThemePalette.BORDER_STRONG;
                }
                default -> {
                    bg = ThemePalette.SURFACE;
                    fg = ThemePalette.TEXT_PRIMARY;
                    borderColor = ThemePalette.BORDER_PRIORITY;
                }
            }
        }

        badge.setBackground(bg);
        badge.setForeground(fg);
        badge.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, 1, true),
                BorderFactory.createEmptyBorder(3, 12, 3, 12)));
        return this;
    }
}
