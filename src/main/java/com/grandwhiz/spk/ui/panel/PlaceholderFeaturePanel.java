package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import java.awt.Color;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import net.miginfocom.swing.MigLayout;

/**
 * Kerangka dasar placeholder halaman fitur (gaya header & breadcrumb whizps-dss)
 * sebelum implementasi panel penuh di Fase 4-5.
 */
public abstract class PlaceholderFeaturePanel extends BaseForm {

    protected PlaceholderFeaturePanel(String iconName, String title, String breadcrumb, String summaryText) {
        init(iconName, title, breadcrumb, summaryText);
    }

    private void init(String iconName, String title, String breadcrumb, String summaryText) {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]8[]12[grow,fill]"));

        JPanel header = new JPanel(new MigLayout("fillx, insets 8 12 8 12", "[]10[]push[]"));
        header.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel iconLabel = new JLabel(SvgIconUtil.icon(iconName, 0.45f));
        JLabel titleLabel = new JLabel(title);
        titleLabel.putClientProperty(FlatClientProperties.STYLE, "font:bold 18;foreground:@accentColor");

        JLabel breadcrumbLabel = new JLabel(breadcrumb);
        breadcrumbLabel.putClientProperty(FlatClientProperties.STYLE, "font:13;foreground:rgb(120,120,120)");

        header.add(iconLabel);
        header.add(titleLabel);
        header.add(breadcrumbLabel);

        JSeparator separator = new JSeparator();
        separator.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(206,206,206)");

        JPanel bodyCard = new JPanel(new MigLayout("fillx, wrap, insets 24", "[grow,fill]", "[]10[]"));
        bodyCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel badge = new JLabel("UI Shell Preview (Fase 0.5)");
        badge.setForeground(ThemePalette.RANK_GOOD_FG);
        badge.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");

        JTextArea info = new JTextArea(summaryText);
        info.setEditable(false);
        info.setOpaque(false);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        info.setForeground(new Color(71, 85, 105));
        info.putClientProperty(FlatClientProperties.STYLE, "font:14");

        bodyCard.add(badge);
        bodyCard.add(info, "growx");

        add(header);
        add(separator);
        add(bodyCard);
    }
}
