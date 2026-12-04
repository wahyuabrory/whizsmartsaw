package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.AppResources;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.shell.BaseForm;
import java.awt.Color;
import java.awt.Image;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;

/**
 * Halaman informasi ringkas sistem dan koneksi server data aktif.
 */
public class AboutPanel extends BaseForm {

    public AboutPanel() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("wrap, fillx, insets 14 16 14 16", "[0, grow, fill]", "[pref!]16[grow]"));
        add(new PageHeaderPanel("Tentang Aplikasi", "OTHER > About", "about.svg"), "growx");

        AppConfig cfg = ServiceRegistry.getInstance().getAppConfig();
        JPanel card = new JPanel(new MigLayout("wrap, fillx, insets 24 28 24 28", "[0, grow, fill]", "[]14[]14[]"));
        card.setMinimumSize(new java.awt.Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JPanel brandHead = new JPanel(new MigLayout("fillx, insets 0", "[pref!]14[0, grow]", "[center]"));
        brandHead.setOpaque(false);

        JPanel logoBadge = new JPanel(new MigLayout("insets 10", "[center]", "[center]"));
        logoBadge.setBackground(ThemePalette.ACCENT_NAVY);
        logoBadge.putClientProperty(FlatClientProperties.STYLE, "arc:12;background:#01305C");
        JLabel logo = new JLabel();
        URL logoUrl = AboutPanel.class.getResource(AppResources.IMG_LOGO_WHITE);
        if (logoUrl != null) {
            Image scaled = new ImageIcon(logoUrl).getImage().getScaledInstance(48, 48, Image.SCALE_SMOOTH);
            logo.setIcon(new ImageIcon(scaled));
        }
        logoBadge.add(logo);

        JPanel titles = new JPanel(new MigLayout("wrap, insets 0", "[0, grow, fill]", "[]4[]"));
        titles.setOpaque(false);
        JLabel title = new JLabel(cfg.getAppName());
        title.setForeground(ThemePalette.ACCENT_NAVY);
        title.putClientProperty(FlatClientProperties.STYLE, "font:bold 17");

        JLabel hotel = new JLabel(cfg.getHotelName() + " | Versi " + cfg.getAppVersion());
        hotel.setForeground(ThemePalette.TEXT_SECONDARY);
        hotel.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");
        titles.add(title, "wmin 0, growx");
        titles.add(hotel, "wmin 0, growx");

        brandHead.add(logoBadge);
        brandHead.add(titles, "wmin 0, growx");

        JPanel sysBox = new JPanel(new MigLayout("wrap, fillx, insets 14 16 14 16", "[0, grow, fill]", "[]8[]8[]"));
        sysBox.setBackground(ThemePalette.SURFACE_SUBTLE);
        sysBox.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));
        sysBox.setMinimumSize(new java.awt.Dimension(0, 0));
        sysBox.add(infoLine("<html><b>Fungsi Utama:</b> Pengelolaan kuesioner kepuasan tamu, pembobotan prioritas layanan, dan pemeringkatan kinerja unit hotel.</html>"), "wmin 0, growx");
        sysBox.add(infoLine("<html><b>Metode Penilaian:</b> Sistem Pendukung Keputusan berbasis pembobotan SMART dan pemeringkatan SAW.</html>"), "wmin 0, growx");
        sysBox.add(infoLine("<html><b>Status Server Data:</b> " + ServiceRegistry.getInstance().getDatabaseConfig().getConnectionSummary() + "</html>"), "wmin 0, growx");

        card.add(brandHead, "growx");
        card.add(sysBox, "growx");

        JPanel center = new JPanel(new MigLayout("fillx, insets 0", "[0, grow, fill]", "[]"));
        center.setOpaque(false);
        center.add(card, "alignx center, w 0:580:580, wmax 580");
        add(center, "growx");
    }

    private static JLabel infoLine(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(ThemePalette.TEXT_PRIMARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:12");
        return l;
    }
}
