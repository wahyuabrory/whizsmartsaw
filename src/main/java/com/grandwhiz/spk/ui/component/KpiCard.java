package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;

/**
 * Kartu KPI seragam untuk ringkasan metrik pada Dashboard.
 */
public class KpiCard extends JPanel {

    private final JLabel lbValue;
    private final JLabel lbCaption;

    public KpiCard(String title, String iconName, Color accentColor) {
        setLayout(new MigLayout("fillx, wrap, insets 14 16 14 16", "[grow,fill]", "[]6[]4[]"));
        putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");
        setBorder(BorderFactory.createMatteBorder(3, 0, 0, 0, accentColor));

        JPanel topRow = new JPanel(new MigLayout("fillx, insets 0", "[]push[]", "[]"));
        topRow.setOpaque(false);

        JLabel lbTitle = new JLabel(title);
        lbTitle.setForeground(ThemePalette.TEXT_SECONDARY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");

        JLabel lbIcon = new JLabel(SvgIconUtil.icon(iconName, 22, 22));

        topRow.add(lbTitle);
        topRow.add(lbIcon);

        lbValue = new JLabel("-");
        lbValue.setForeground(ThemePalette.TEXT_PRIMARY);
        lbValue.putClientProperty(FlatClientProperties.STYLE, "font:bold 18");

        lbCaption = new JLabel(" ");
        lbCaption.setForeground(ThemePalette.TEXT_MUTED);
        lbCaption.putClientProperty(FlatClientProperties.STYLE, "font:11");

        add(topRow, "growx");
        add(lbValue, "growx");
        add(lbCaption, "growx");
    }

    public void setMetric(String value, String caption) {
        String safeVal = value != null && !value.isBlank() ? value : "-";
        String safeCap = caption != null && !caption.isBlank() ? caption : " ";
        lbValue.setText(safeVal);
        lbValue.setToolTipText(safeVal);
        lbCaption.setText(safeCap);
        lbCaption.setToolTipText(safeCap);
    }
}
