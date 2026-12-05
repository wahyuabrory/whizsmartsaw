package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatLineBorder;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import java.awt.Insets;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Helper terpusat untuk radius sudut dan garis batas membulat (anti-aliased) agar
 * tampilan kartu, sub-panel, banner, dan badge pil seragam serta tidak kaku.
 */
public final class RoundedStyleUtil {

    public static final int ARC_CARD = 14;
    public static final int ARC_SUB_CARD = 12;
    public static final int ARC_CONTROL = 10;
    public static final int ARC_SCROLL = 8;
    public static final int ARC_LOGIN_CARD = 18;
    public static final int ARC_PILL = 999;

    private RoundedStyleUtil() {
    }

    /**
     * Menerapkan tampilan kartu utama putih dengan sudut membulat 14px dan border halus.
     */
    public static void styleCard(JPanel panel) {
        styleBox(panel, ThemePalette.SURFACE, ThemePalette.BORDER, ARC_CARD);
    }

    /**
     * Menerapkan tampilan sub-kotak atau strip ringkasan dengan sudut membulat 12px.
     */
    public static void styleSubtleBox(JPanel panel, Color background, Color borderColor) {
        styleBox(panel, background, borderColor, ARC_SUB_CARD);
    }

    /**
     * Menerapkan tampilan panel dengan warna latar, warna border, dan radius sudut kustom.
     */
    public static void styleBox(JPanel panel, Color background, Color borderColor, int arc) {
        panel.setBackground(background);
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:" + arc + ";background:" + toHex(background));
        panel.setBorder(new FlatLineBorder(new Insets(1, 1, 1, 1), borderColor, 1f, arc));
    }

    /**
     * Menerapkan tampilan banner label satu/multi baris dengan sudut membulat 12px.
     */
    public static void styleBannerLabel(
            JLabel label, Color background, Color foreground, Color borderColor, int padV, int padH, String fontStyle) {
        label.setOpaque(true);
        label.setBackground(background);
        label.setForeground(foreground);
        label.putClientProperty(FlatClientProperties.STYLE, fontStyle + ";arc:" + ARC_SUB_CARD);
        label.setBorder(new FlatLineBorder(new Insets(padV, padH, padV, padH), borderColor, 1f, ARC_SUB_CARD));
    }

    /**
     * Menerapkan tampilan badge berbentuk pil membulat penuh (arc 999).
     */
    public static void stylePillBadge(
            JLabel label, Color background, Color foreground, Color borderColor, int padV, int padH, String fontStyle) {
        label.setOpaque(true);
        label.setBackground(background);
        label.setForeground(foreground);
        label.putClientProperty(FlatClientProperties.STYLE, fontStyle + ";arc:" + ARC_PILL);
        label.setBorder(new FlatLineBorder(new Insets(padV, padH, padV, padH), borderColor, 1f, ARC_PILL));
    }

    /**
     * Menerapkan border membulat halus untuk JScrollPane di dalam kartu atau dialog.
     */
    public static void styleScrollBorder(JScrollPane scrollPane, Color borderColor) {
        scrollPane.setBorder(new FlatLineBorder(new Insets(1, 1, 1, 1), borderColor, 1f, ARC_SCROLL));
    }

    private static String toHex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }
}
