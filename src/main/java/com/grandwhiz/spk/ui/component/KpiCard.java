package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;

/**
 * Kartu KPI modern putih-biru dengan garis aksen atas #01305C dan ikon vektor monokrom.
 */
public class KpiCard extends JPanel {

    private final JLabel lbTitle;
    private final JLabel lbValue;
    private final JLabel lbSubtitle;

    public KpiCard(String title, String iconName, Color accentColor) {
        setLayout(new MigLayout("wrap 2, fillx, insets 12 14 12 14", "[0, grow][pref!]", "[]6[]4[]"));
        setMinimumSize(new Dimension(0, 88));
        setBackground(ThemePalette.SURFACE);
        putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        Color strip = accentColor != null ? accentColor : ThemePalette.ACCENT_NAVY;
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 1, 1, 1, strip),
                BorderFactory.createEmptyBorder(2, 2, 2, 2)));

        lbTitle = new JLabel("<html>" + title + "</html>");
        lbTitle.setForeground(ThemePalette.TEXT_SECONDARY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");

        JLabel lbIcon = new JLabel(SvgIconUtil.tinted(iconName, 18, 18, ThemePalette.ACCENT_NAVY));

        lbValue = new JLabel("-");
        lbValue.setForeground(ThemePalette.TEXT_PRIMARY);
        lbValue.putClientProperty(FlatClientProperties.STYLE, "font:bold 17");

        lbSubtitle = new JLabel(" ");
        lbSubtitle.setForeground(ThemePalette.TEXT_SECONDARY);
        lbSubtitle.putClientProperty(FlatClientProperties.STYLE, "font:11");

        add(lbTitle, "wmin 0, growx");
        add(lbIcon, "align right");
        add(lbValue, "span 2, wmin 0, growx");
        add(lbSubtitle, "span 2, wmin 0, growx");
    }

    public void setData(String value, String subtitle) {
        lbValue.setText(value == null || value.isBlank() ? "-" : value);
        lbSubtitle.setText(subtitle == null || subtitle.isBlank() ? " " : subtitle);
    }
}
