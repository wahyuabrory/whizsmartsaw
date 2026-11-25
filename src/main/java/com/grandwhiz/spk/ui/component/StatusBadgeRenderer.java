package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.TableCellRenderer;

/**
 * Renderer sel JTable berbentuk pil badge berwarna semantik untuk status peringkat,
 * tipe kriteria, peran user, dan status aktif.
 */
public class StatusBadgeRenderer extends JPanel implements TableCellRenderer {

    private final JLabel badgeLabel = new JLabel();

    public StatusBadgeRenderer() {
        setLayout(new GridBagLayout());
        setOpaque(true);
        badgeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        badgeLabel.putClientProperty(FlatClientProperties.STYLE, "arc:12;font:bold 11;margin:3,10,3,10");
        add(badgeLabel);
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        String text = value != null ? value.toString() : "";
        badgeLabel.setText(text);

        Color fg = ThemePalette.TEXT_SECONDARY;
        Color bg = new Color(241, 245, 249);

        switch (text) {
            case "Layanan Unggulan", "Aktif", "MANAJER" -> {
                fg = ThemePalette.RANK_EXCELLENT_FG;
                bg = ThemePalette.RANK_EXCELLENT_BG;
            }
            case "Performa Baik", "BENEFIT" -> {
                fg = ThemePalette.RANK_GOOD_FG;
                bg = ThemePalette.RANK_GOOD_BG;
            }
            case "Perlu Pemantauan", "COST" -> {
                fg = ThemePalette.RANK_MONITOR_FG;
                bg = ThemePalette.RANK_MONITOR_BG;
            }
            case "Prioritas Utama Perbaikan" -> {
                fg = ThemePalette.RANK_PRIORITY_FG;
                bg = ThemePalette.RANK_PRIORITY_BG;
            }
            case "ADMIN" -> {
                fg = ThemePalette.ACCENT_NAVY;
                bg = new Color(224, 231, 255);
            }
            case "Nonaktif" -> {
                fg = ThemePalette.TEXT_SECONDARY;
                bg = new Color(241, 245, 249);
            }
            default -> {
                // Gunakan warna default netral
            }
        }

        badgeLabel.setForeground(fg);
        badgeLabel.setBackground(bg);
        badgeLabel.setOpaque(true);

        setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
        return this;
    }
}
