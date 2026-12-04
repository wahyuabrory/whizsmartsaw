package com.grandwhiz.spk.config;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.roboto.FlatRobotoFont;
import java.awt.Font;
import javax.swing.UIManager;

/**
 * Inisialisasi FlatLaf Light Theme Putih-Biru Navy dengan font Roboto (presisi metrik Windows).
 */
public final class ThemeSetup {

    private ThemeSetup() {
    }

    public static void setup() {
        FlatRobotoFont.install();
        FlatLaf.registerCustomDefaultsSource("com.grandwhiz.spk.themes");
        UIManager.put("defaultFont", new Font(FlatRobotoFont.FAMILY, Font.PLAIN, 13));
        UIManager.put("TextField.font", new Font(FlatRobotoFont.FAMILY, Font.PLAIN, 13));
        UIManager.put("Button.font", new Font(FlatRobotoFont.FAMILY, Font.PLAIN, 13));
        UIManager.put("Label.font", new Font(FlatRobotoFont.FAMILY, Font.PLAIN, 13));
        UIManager.put("Table.font", new Font(FlatRobotoFont.FAMILY, Font.PLAIN, 12));
        UIManager.put("TableHeader.font", new Font(FlatRobotoFont.FAMILY, Font.BOLD, 12));
        FlatLightLaf.setup();
    }
}
