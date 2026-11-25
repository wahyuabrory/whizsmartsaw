package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.ui.AppResources;
import java.awt.Graphics;
import java.awt.Image;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.border.TitledBorder;
import javax.swing.text.DefaultCaret;
import net.miginfocom.swing.MigLayout;

/**
 * Panel informasi aplikasi dan pustaka untuk dialog About.
 */
public class AboutPanel extends JPanel {

    public AboutPanel() {
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx,wrap,insets 0 20 12 20,width 500", "[fill,330::]", ""));

        JLabel imageLogo = new JLabel();
        URL logoUrl = getClass().getResource(AppResources.IMAGE_BASE + "Logo.png");
        if (logoUrl != null) {
            Image scaled = new ImageIcon(logoUrl).getImage().getScaledInstance(100, 100, Image.SCALE_SMOOTH);
            imageLogo.setIcon(new ImageIcon(scaled));
        }

        JTextPane title = createText(AppConfig.get("app.name", "Sistem Pendukung Keputusan"));
        title.putClientProperty(FlatClientProperties.STYLE, "font:bold +6");

        JTextPane subtitle = createText(
                AppConfig.get("hotel.name", "Hotel Grand Whiz Poins Simatupang")
                        + " (" + AppConfig.get("app.subtitle", "Metode SMART & SAW") + ")");
        subtitle.putClientProperty(FlatClientProperties.STYLE, "font:bold +3;foreground:@accentColor");

        JTextPane description = createText("");
        description.setContentType("text/html");
        description.setText("<html>" + AppConfig.get("app.detail", "") + "</html>");

        add(imageLogo);
        add(title);
        add(subtitle);
        add(description);
        add(createSystemInformation());
        add(createLibraryInformation());
    }

    private JTextPane createText(String text) {
        JTextPane textPane = new JTextPane();
        textPane.setOpaque(false);
        textPane.setBorder(BorderFactory.createEmptyBorder());
        textPane.setText(text);
        textPane.setEditable(false);
        textPane.setCaret(new DefaultCaret() {
            @Override
            public void paint(Graphics g) {
            }
        });
        return textPane;
    }

    private JPanel createSystemInformation() {
        JPanel panel = new JPanel(new MigLayout("fillx", "[fill]", ""));
        panel.setBorder(new TitledBorder("Informasi Sistem"));
        JTextPane textPane = createText("");
        textPane.setContentType("text/html");
        String info = String.format(
                "<html><b>Versi Aplikasi:</b> %s<br/>"
                        + "<b>Java Runtime:</b> %s (%s)<br/>"
                        + "<b>Basis Data:</b> Embedded SQLite + Flyway Migration<br/>"
                        + "<b>Sistem Operasi:</b> %s %s</html>",
                AppConfig.get("app.version", "1.0.0"),
                System.getProperty("java.version"),
                System.getProperty("java.vendor"),
                System.getProperty("os.name"),
                System.getProperty("os.arch"));
        textPane.setText(info);
        panel.add(textPane);
        return panel;
    }

    private JPanel createLibraryInformation() {
        JPanel panel = new JPanel(new MigLayout("fillx", "[fill]", ""));
        panel.setBorder(new TitledBorder("Pustaka Utama"));
        JTextPane textPane = createText("");
        textPane.setContentType("text/html");
        textPane.setText(
                "<html>FlatLaf 3.5.4 &bull; Raven Modal Dialog 2.1.0 &bull; MigLayout 11.4.2<br/>"
                        + "SQLite JDBC &bull; Flyway 10 &bull; OpenPDF 2.0 &bull; JFreeChart 1.5 &bull; jBCrypt</html>");
        panel.add(textPane);
        return panel;
    }
}
