package com.grandwhiz.spk.ui.component;

import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import javax.swing.border.AbstractBorder;

/**
 * Border kartu membulat dengan aksen garis vertikal kiri berwarna Navy agar seragam dengan kartu lain.
 */
public class RoundedAccentBorder extends AbstractBorder {

    private final Color accentColor;
    private final Color borderColor;
    private final int arc;
    private final int accentWidth;

    public RoundedAccentBorder() {
        this(ThemePalette.ACCENT_NAVY, ThemePalette.BORDER, RoundedStyleUtil.ARC_SUB_CARD, 4);
    }

    public RoundedAccentBorder(Color accentColor, Color borderColor, int arc, int accentWidth) {
        this.accentColor = accentColor;
        this.borderColor = borderColor;
        this.arc = arc;
        this.accentWidth = accentWidth;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape outer = new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1f, height - 1f, arc, arc);

            Shape oldClip = g2.getClip();
            Area leftStrip = new Area(outer);
            leftStrip.intersect(new Area(new java.awt.Rectangle(x, y, accentWidth + 2, height)));
            g2.setColor(accentColor);
            g2.fill(leftStrip);

            g2.setClip(oldClip);
            g2.setColor(borderColor);
            g2.draw(outer);
        } finally {
            g2.dispose();
        }
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(1, accentWidth + 2, 1, 1);
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        insets.set(1, accentWidth + 2, 1, 1);
        return insets;
    }
}
