package com.grandwhiz.spk.app;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.config.ThemeSetup;
import com.grandwhiz.spk.repository.DatabaseConfig;
import com.grandwhiz.spk.repository.FlywayMigrator;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.AppResources;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.net.URL;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Titik masuk utama aplikasi desktop SPK Kepuasan Layanan Hotel Grand Whiz Poins Simatupang.
 */
public final class MainApp extends JFrame {

    private static final Logger LOG = LoggerFactory.getLogger(MainApp.class);

    public MainApp() {
        initWindow();
    }

    private void initWindow() {
        AppConfig config = ServiceRegistry.getInstance().getAppConfig();
        setTitle(config.getAppName());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1024, 680));
        setSize(new Dimension(1280, 768));
        setLocationRelativeTo(null);
        setBackground(ThemePalette.CANVAS);

        // Gunakan window header Windows terpisah di atas konten agar tombol _ [ ] X tidak menabrak toolbar
        getRootPane().putClientProperty(FlatClientProperties.USE_WINDOW_DECORATIONS, Boolean.TRUE);
        getRootPane().putClientProperty(FlatClientProperties.FULL_WINDOW_CONTENT, Boolean.FALSE);

        URL iconUrl = MainApp.class.getResource(AppResources.IMG_LOGO_WHITE);
        if (iconUrl != null) {
            ImageIcon raw = new ImageIcon(iconUrl);
            java.awt.image.BufferedImage navyIcon = new java.awt.image.BufferedImage(
                    raw.getIconWidth(), raw.getIconHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g2 = navyIcon.createGraphics();
            g2.drawImage(raw.getImage(), 0, 0, null);
            g2.setComposite(java.awt.AlphaComposite.SrcIn);
            g2.setColor(ThemePalette.ACCENT_NAVY);
            g2.fillRect(0, 0, navyIcon.getWidth(), navyIcon.getHeight());
            g2.dispose();
            setIconImage(navyIcon);
        } else {
            URL fallbackUrl = MainApp.class.getResource(AppResources.IMG_LOGO);
            if (fallbackUrl != null) {
                setIconImage(Toolkit.getDefaultToolkit().getImage(fallbackUrl));
            }
        }

        NavigationManager.install(this);
        NavigationManager.showLogin();
    }

    public static void main(String[] args) {
        ThemeSetup.setup();

        AppConfig appConfig;
        try {
            appConfig = AppConfig.load();
            DatabaseConfig dbConfig = DatabaseConfig.fromAppConfig(appConfig);
            FlywayMigrator.migrate(dbConfig);
            ServiceRegistry.initialize(appConfig, dbConfig);
        } catch (Exception ex) {
            LOG.error("Gagal menginisialisasi koneksi server data", ex);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null,
                    "Tidak dapat terhubung ke server basis data.\n"
                            + "Pastikan layanan basis data aktif pada port 3306\n"
                            + "dan pengaturan di ./config/db.properties sesuai.\n\nDetail: " + ex.getMessage(),
                    "Koneksi Basis Data Gagal",
                    JOptionPane.ERROR_MESSAGE));
            return;
        }

        SwingUtilities.invokeLater(() -> {
            MainApp frame = new MainApp();
            frame.setVisible(true);
        });
    }
}
