package com.grandwhiz.spk.config;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.roboto.FlatRobotoFont;
import com.grandwhiz.spk.ui.AppResources;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import javax.swing.UIManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Inisialisasi tema FlatLightLaf, FlatLaf.properties, fon Poppins (classpath), dan Roboto.
 */
public final class ThemeSetup {

    private static final Logger LOG = LoggerFactory.getLogger(ThemeSetup.class);

    private ThemeSetup() {
    }

    public static void apply() {
        FlatLaf.registerCustomDefaultsSource("com.grandwhiz.spk.themes");
        FlatRobotoFont.install();

        Font defaultPoppins = registerClasspathFont(AppResources.FONT_BASE + "Poppins-Regular.ttf");
        registerClasspathFont(AppResources.FONT_BASE + "Poppins-Bold.ttf");

        if (defaultPoppins != null) {
            UIManager.put("defaultFont", defaultPoppins.deriveFont(Font.PLAIN, 12f));
        } else {
            UIManager.put("defaultFont", new Font(FlatRobotoFont.FAMILY, Font.PLAIN, 12));
        }

        FlatLightLaf.setup();
    }

    private static Font registerClasspathFont(String resourcePath) {
        try (InputStream in = ThemeSetup.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                LOG.warn("Resource fon tidak ditemukan di classpath: {}", resourcePath);
                return null;
            }
            Font font = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        } catch (FontFormatException | IOException ex) {
            LOG.warn("Gagal mendaftarkan fon {}: {}", resourcePath, ex.getMessage());
            return null;
        }
    }
}
