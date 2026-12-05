package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.TableCellRenderer;

/**
 * Renderer badge status berbentuk pil pada JTable menggunakan palet Putih-Biru-Netral + teks eksplisit (WCAG 1.4.1).
 */
public class StatusBadgeRenderer extends JPanel implements TableCellRenderer {

    private final PillBadgeLabel badge = new PillBadgeLabel();

    public StatusBadgeRenderer() {
        setLayout(new GridBagLayout());
        setOpaque(true);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setOpaque(false);
        badge.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");
        badge.setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));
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

        badge.setPillColors(bg, borderColor);
        badge.setForeground(fg);
        return this;
    }

    private static final class PillBadgeLabel extends JLabel {

        private Color fillColor = ThemePalette.SURFACE;
        private Color strokeColor = ThemePalette.BORDER_PRIORITY;

        private void setPillColors(Color fillColor, Color strokeColor) {
            this.fillColor = fillColor;
            this.strokeColor = strokeColor;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                float w = getWidth();
                float h = getHeight();
                float arc = h - 1f;
                RoundRectangle2D pill = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, arc, arc);
                g2.setColor(fillColor);
                g2.fill(pill);
                g2.setColor(strokeColor);
                g2.draw(pill);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
