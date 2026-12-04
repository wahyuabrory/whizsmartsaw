package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;

/**
 * Header halaman standar di atas area kerja: ikon vektor + judul di kiri, breadcrumb di kanan.
 */
public class PageHeaderPanel extends JPanel {

    public PageHeaderPanel(String title, String breadcrumb, String iconName) {
        setLayout(new MigLayout("fillx, insets 10 16 10 16", "[pref!][0, grow][pref!]", "[center]"));
        setMinimumSize(new java.awt.Dimension(0, 0));
        setBackground(ThemePalette.SURFACE);
        putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbIcon = new JLabel(SvgIconUtil.navy(iconName, 20));
        JLabel lbTitle = new JLabel(title);
        lbTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 16");

        JLabel lbCrumb = new JLabel(breadcrumb);
        lbCrumb.setForeground(ThemePalette.TEXT_SECONDARY);
        lbCrumb.putClientProperty(FlatClientProperties.STYLE, "font:12");

        add(lbIcon, "gapright 8");
        add(lbTitle, "wmin 0, growx");
        add(lbCrumb, "wmin 0, align right");
    }
}
