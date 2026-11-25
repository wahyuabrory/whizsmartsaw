package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.grandwhiz.spk.ui.AppResources;
import java.awt.Color;
import javax.swing.UIManager;

/**
 * Helper pemuat ikon SVG dari classpath dengan pewarnaan dinamis UIManager.
 */
public final class SvgIconUtil {

    private static final Color DEFAULT_STROKE = Color.decode("#969696");

    private SvgIconUtil() {
    }

    public static FlatSVGIcon icon(String name, float scale) {
        return new FlatSVGIcon(AppResources.ICON_BASE + name, scale);
    }

    public static FlatSVGIcon icon(String name, int width, int height) {
        return new FlatSVGIcon(AppResources.ICON_BASE + name, width, height);
    }

    public static FlatSVGIcon uiColoredIcon(String name, float scale, String uiColorKey) {
        FlatSVGIcon icon = new FlatSVGIcon(AppResources.ICON_BASE + name, scale);
        FlatSVGIcon.ColorFilter filter = new FlatSVGIcon.ColorFilter(sourceColor -> {
            Color color = UIManager.getColor(uiColorKey);
            return color != null ? color : sourceColor;
        });
        icon.setColorFilter(filter);
        return icon;
    }

    public static FlatSVGIcon coloredIcon(String name, float scale, Color targetColor) {
        FlatSVGIcon icon = new FlatSVGIcon(AppResources.ICON_BASE + name, scale);
        FlatSVGIcon.ColorFilter filter = new FlatSVGIcon.ColorFilter();
        filter.add(DEFAULT_STROKE, targetColor);
        icon.setColorFilter(filter);
        return icon;
    }
}
