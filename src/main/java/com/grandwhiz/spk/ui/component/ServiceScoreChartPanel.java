package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.service.ChartFactoryService;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.config.ThemePalette;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;

/**
 * Panel wrapper JFreeChart horizontal bar chart palet Putih-Biru untuk Dashboard & Laporan.
 */
public class ServiceScoreChartPanel extends JPanel {

    private final JPanel container = new JPanel(new BorderLayout());

    public ServiceScoreChartPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]8[0, grow, fill]"));
        setMinimumSize(new Dimension(0, 200));
        setBackground(ThemePalette.SURFACE);
        putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbTitle = new JLabel("Grafik Perbandingan Skor Layanan");
        lbTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");
        add(lbTitle);

        container.setOpaque(false);
        add(container, "grow, push");
    }

    public static JFreeChart createChart(SmartSawOutput output) {
        return ChartFactoryService.createPreferenceBarChart(output);
    }

    public void setOutput(SmartSawOutput output) {
        container.removeAll();
        if (output == null || output.rankedDetails().isEmpty()) {
            JLabel empty = new JLabel("Belum ada hasil penilaian pada periode terpilih.");
            empty.setForeground(ThemePalette.TEXT_SECONDARY);
            empty.setHorizontalAlignment(JLabel.CENTER);
            container.add(empty, BorderLayout.CENTER);
        } else {
            JFreeChart chart = createChart(output);
            ChartPanel chartPanel = new ChartPanel(chart);
            chartPanel.setPopupMenu(null);
            chartPanel.setDomainZoomable(false);
            chartPanel.setRangeZoomable(false);
            chartPanel.setBackground(ThemePalette.SURFACE);
            container.add(chartPanel, BorderLayout.CENTER);
        }
        container.revalidate();
        container.repaint();
    }
}
