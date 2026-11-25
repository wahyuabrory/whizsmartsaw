package com.grandwhiz.spk.app;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.config.MigrationRunner;
import com.grandwhiz.spk.config.ThemeSetup;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.AppResources;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.net.URL;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entry point resmi aplikasi SPK Penilaian Tingkat Pelayanan Hotel Grand Whiz Poins Simatupang.
 */
public final class MainApp extends JFrame {

    private static final Logger LOG = LoggerFactory.getLogger(MainApp.class);

    public MainApp() {
        initFrame();
    }

    private void initFrame() {
        setTitle(AppConfig.get("hotel.name", "Hotel Grand Whiz Poins Simatupang")
                + " — " + AppConfig.get("app.name", "Sistem Pendukung Keputusan"));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        getRootPane().putClientProperty(FlatClientProperties.FULL_WINDOW_CONTENT, true);

        URL iconUrl = getClass().getResource(AppResources.IMAGE_BASE + "Logo_White.png");
        if (iconUrl != null) {
            setIconImage(new ImageIcon(iconUrl).getImage());
        }

        setMinimumSize(new Dimension(1024, 680));
        setSize(new Dimension(1280, 768));
        setLocationRelativeTo(null);

        NavigationManager.install(this);
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) ->
                LOG.error("Uncaught exception pada thread {}", thread.getName(), throwable));

        try {
            AppConfig.load();
            AppConfig.ensureRuntimeDirectories();
            DatabaseManager dbManager = DatabaseManager.createDefault();
            MigrationRunner.migrate(dbManager);
            ServiceRegistry.initialize(dbManager);
        } catch (RuntimeException ex) {
            LOG.error("Inisialisasi basis data gagal saat startup", ex);
            JOptionPane.showMessageDialog(
                    null,
                    "Gagal menyiapkan basis data lokal:\n" + ex.getMessage(),
                    "Kesalahan Startup",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        ThemeSetup.apply();

        EventQueue.invokeLater(() -> {
            MainApp app = new MainApp();
            app.setVisible(true);
            LOG.info("UI Shell SPK Grand Whiz berhasil dijalankan.");
        });
    }
}
