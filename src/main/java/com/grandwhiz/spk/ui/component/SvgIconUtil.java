package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.ui.AppResources;
import java.awt.Color;
import javax.swing.UIManager;

/**
 * Helper pemuat ikon vektor SVG monokrom dengan pewarnaan dinamis sesuai palet Putih-Biru.
 */
public final class SvgIconUtil {

    private SvgIconUtil() {
    }

    public static FlatSVGIcon icon(String name, float scale) {
        return tinted(name, scale, ThemePalette.ACCENT_NAVY);
    }

    public static FlatSVGIcon icon(String name, int width, int height) {
        FlatSVGIcon svg = new FlatSVGIcon(AppResources.ICON_BASE + name, width, height);
        svg.setColorFilter(monoFilter(ThemePalette.ACCENT_NAVY));
        return svg;
    }

    public static FlatSVGIcon tinted(String name, int width, int height, Color targetColor) {
        FlatSVGIcon svg = new FlatSVGIcon(AppResources.ICON_BASE + name, width, height);
        svg.setColorFilter(monoFilter(targetColor));
        return svg;
    }

    public static FlatSVGIcon tinted(String name, float scale, Color targetColor) {
        FlatSVGIcon svg = new FlatSVGIcon(AppResources.ICON_BASE + name, scale);
        svg.setColorFilter(monoFilter(targetColor));
        return svg;
    }

    public static FlatSVGIcon white(String name, int size) {
        return tinted(name, size, size, Color.WHITE);
    }

    public static FlatSVGIcon navy(String name, int size) {
        return tinted(name, size, size, ThemePalette.ACCENT_NAVY);
    }

    public static FlatSVGIcon muted(String name, int size) {
        return tinted(name, size, size, ThemePalette.TEXT_SECONDARY);
    }

    public static FlatSVGIcon uiColoredIcon(String name, float scale, String uiColorKey) {
        FlatSVGIcon svg = new FlatSVGIcon(AppResources.ICON_BASE + name, scale);
        svg.setColorFilter(new FlatSVGIcon.ColorFilter(source -> {
            Color resolved = UIManager.getColor(uiColorKey);
            return resolved != null ? resolved : ThemePalette.ACCENT_NAVY;
        }));
        return svg;
    }

    private static FlatSVGIcon.ColorFilter monoFilter(Color target) {
        return new FlatSVGIcon.ColorFilter(source ->
                (source != null && source.getAlpha() > 0) ? target : source);
    }
}
