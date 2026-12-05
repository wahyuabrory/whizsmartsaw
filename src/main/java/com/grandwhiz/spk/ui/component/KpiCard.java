package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.AbstractBorder;
import net.miginfocom.swing.MigLayout;

/**
 * Kartu KPI modern putih-biru dengan sudut membulat, garis aksen atas #01305C, dan ikon vektor monokrom.
 */
public class KpiCard extends JPanel {

    private final JLabel lbTitle;
    private final JLabel lbValue;
    private final JLabel lbSubtitle;

    public KpiCard(String title, String iconName, Color accentColor) {
        setLayout(new MigLayout("wrap 2, fillx, insets 10 12 10 12", "[0, grow][pref!]", "[]4[]3[]"));
        setMinimumSize(new Dimension(0, 88));
        setBackground(ThemePalette.SURFACE);
        putClientProperty(FlatClientProperties.STYLE, "arc:" + RoundedStyleUtil.ARC_CARD + ";background:#FFFFFF");
        Color strip = accentColor != null ? accentColor : ThemePalette.ACCENT_NAVY;
        setBorder(new RoundedTopAccentBorder(strip, ThemePalette.BORDER, RoundedStyleUtil.ARC_CARD, 4));

        lbTitle = new JLabel("<html>" + title + "</html>");
        lbTitle.setForeground(ThemePalette.TEXT_SECONDARY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");

        JLabel lbIcon = new JLabel(SvgIconUtil.tinted(iconName, 16, 16, ThemePalette.ACCENT_NAVY));

        lbValue = new JLabel("-");
        lbValue.setForeground(ThemePalette.TEXT_PRIMARY);
        lbValue.putClientProperty(FlatClientProperties.STYLE, "font:bold 16");

        lbSubtitle = new JLabel(" ");
        lbSubtitle.setForeground(ThemePalette.TEXT_SECONDARY);
        lbSubtitle.putClientProperty(FlatClientProperties.STYLE, "font:11");

        add(lbTitle, "wmin 0, growx");
        add(lbIcon, "align right");
        add(lbValue, "span 2, wmin 0, growx");
        add(lbSubtitle, "span 2, wmin 0, growx");
    }

    public void setData(String value, String subtitle) {
        lbValue.setText(value == null || value.isBlank() ? "-" : value);
        if (subtitle == null || subtitle.isBlank()) {
            lbSubtitle.setText(" ");
        } else {
            lbSubtitle.setText("<html>" + escapeHtml(subtitle) + "</html>");
        }
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class RoundedTopAccentBorder extends AbstractBorder {

        private final Color accentColor;
        private final Color borderColor;
        private final int arc;
        private final int accentHeight;

        private RoundedTopAccentBorder(Color accentColor, Color borderColor, int arc, int accentHeight) {
            this.accentColor = accentColor;
            this.borderColor = borderColor;
            this.arc = arc;
            this.accentHeight = accentHeight;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Shape outer = new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1f, height - 1f, arc, arc);

                Area topStrip = new Area(outer);
                topStrip.intersect(new Area(new Rectangle(x, y, width, accentHeight)));
                g2.setColor(accentColor);
                g2.fill(topStrip);

                g2.setColor(borderColor);
                g2.draw(outer);
            } finally {
                g2.dispose();
            }
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(accentHeight + 1, 2, 2, 2);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(accentHeight + 1, 2, 2, 2);
            return insets;
        }
    }
}
