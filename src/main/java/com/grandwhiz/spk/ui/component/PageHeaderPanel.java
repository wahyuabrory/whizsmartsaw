package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import net.miginfocom.swing.MigLayout;

/**
 * Header halaman standar bergaya whizps-dss dengan ikon, judul, dan breadcrumb kanan.
 */
public class PageHeaderPanel extends JPanel {

    public PageHeaderPanel(String iconName, String title, String breadcrumb) {
        setOpaque(false);
        setLayout(new MigLayout("fillx, wrap, insets 0", "[fill]", "[]6[]"));

        JPanel card = new JPanel(new MigLayout("fillx, insets 8 14 8 14", "[]10[]push[]"));
        card.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel iconLabel = new JLabel(SvgIconUtil.icon(iconName, 0.45f));
        JLabel titleLabel = new JLabel(title);
        titleLabel.putClientProperty(FlatClientProperties.STYLE, "font:bold 18;foreground:@accentColor");

        JLabel breadcrumbLabel = new JLabel(breadcrumb);
        breadcrumbLabel.putClientProperty(FlatClientProperties.STYLE, "font:13;foreground:rgb(120,120,120)");

        card.add(iconLabel);
        card.add(titleLabel);
        card.add(breadcrumbLabel);

        JSeparator separator = new JSeparator();
        separator.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(206,206,206)");

        add(card);
        add(separator);
    }
}
