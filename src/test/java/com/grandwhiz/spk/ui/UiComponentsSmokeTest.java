package com.grandwhiz.spk.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.SawCalculationRun;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.UnitRawAggregate;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.SmartSawCalculator;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.ServiceScoreChartPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.SidebarPanel;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.FocusTraversalPolicy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import org.jfree.chart.JFreeChart;
import org.junit.jupiter.api.Test;

class UiComponentsSmokeTest {

    @Test
    void chartPanelGeneratesSortedWhiteBlueHorizontalBarChart() {
        List<ServqualCriterion> criteria = List.of(
                new ServqualCriterion(1, "C1", "Tangibles", "BENEFIT", ""),
                new ServqualCriterion(2, "C2", "Reliability", "BENEFIT", ""),
                new ServqualCriterion(3, "C3", "Responsiveness", "BENEFIT", ""),
                new ServqualCriterion(4, "C4", "Assurance", "BENEFIT", ""),
                new ServqualCriterion(5, "C5", "Empathy", "BENEFIT", ""));

        List<UnitRawAggregate> units = List.of(
                new UnitRawAggregate(1, "A1", "Front Office", 50, 4.22, 4.20, 4.18, 4.36, 4.40),
                new UnitRawAggregate(2, "A2", "Housekeeping", 50, 3.66, 3.78, 3.80, 4.02, 3.80),
                new UnitRawAggregate(3, "A3", "Restoran", 50, 4.10, 4.36, 3.92, 4.24, 4.20),
                new UnitRawAggregate(4, "A4", "Room Service", 50, 3.42, 3.34, 3.02, 3.50, 3.50),
                new UnitRawAggregate(5, "A5", "Rekreasi", 50, 3.56, 3.60, 3.80, 3.96, 3.84),
                new UnitRawAggregate(6, "A6", "Banquet", 50, 3.82, 4.18, 3.90, 4.28, 4.26));

        SmartSawCalculator calc = new SmartSawCalculator();
        List<PeriodWeight> weights = calc.normalizeWeights(1L, criteria, new int[]{80, 95, 85, 75, 65});
        SmartSawOutput out = calc.calculate(units, weights,
                new SawCalculationRun(1L, 1L, 1L, "Admin", Instant.now(), true, "Test"));

        JFreeChart chart = ServiceScoreChartPanel.createChart(out);
        assertNotNull(chart);
        assertEquals(6, chart.getCategoryPlot().getDataset().getColumnCount());
        assertEquals("#1 A1 - Front Office", chart.getCategoryPlot().getDataset().getColumnKey(0));
        assertEquals("#6 A4 - Room Service", chart.getCategoryPlot().getDataset().getColumnKey(5));

        Color barTop = (Color) chart.getCategoryPlot().getRenderer().getItemPaint(0, 0);
        Color barBottom = (Color) chart.getCategoryPlot().getRenderer().getItemPaint(0, 5);
        assertEquals(ThemePalette.ACCENT_NAVY, barTop);
        assertEquals(ThemePalette.BLUE_PRIORITY, barBottom);
        assertTrue(barTop.getBlue() >= barTop.getRed());
    }

    @Test
    void statusBadgeRendererRendersWhiteBlueBadgesCleanly() {
        StatusBadgeRenderer renderer = new StatusBadgeRenderer();
        JTable dummy = new JTable();
        String[] statuses = {
            "FINAL", "DRAFT", "BENEFIT", "COST", "Admin", "Manajer", "Aktif", "Nonaktif", "Naik (+1)", "Turun (-1)", "Tetap"
        };
        for (String s : statuses) {
            Component comp = renderer.getTableCellRendererComponent(dummy, s, false, false, 0, 0);
            assertNotNull(comp);
        }
    }

    @Test
    void pageHeaderHasNoLeftIconAndAppConfigDefaultsReportToDownloads() {
        PageHeaderPanel header = new PageHeaderPanel("Manajemen Periode Evaluasi", "MASTER > Periode Evaluasi", "weight.svg");
        for (Component c : header.getComponents()) {
            if (c instanceof JLabel lbl) {
                assertFalse(lbl.getIcon() != null, "PageHeaderPanel tidak boleh menampilkan ikon/logo");
            }
        }

        AppConfig cfg = AppConfig.load();
        Path expectedDownloads = Path.of(System.getProperty("user.home", "."), "Downloads").toAbsolutePath().normalize();
        if (Files.isDirectory(expectedDownloads)) {
            assertEquals(expectedDownloads, cfg.getReportDirectory());
        }
        assertNotNull(UiComponentsSmokeTest.class.getResource(cfg.getPdfHotelLogoClasspath()));
    }

    @Test
    void tableStyleUtilAlignsHeadersWithRenderersAndExplicitColumns() {
        DefaultTableModel model = new DefaultTableModel(new Object[]{"Nama", "Status", "Skor", "Kode"}, 0);
        JTable table = new JTable(model);
        TableStyleUtil.applyDefaultStyle(table);
        table.getColumnModel().getColumn(1).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        TableStyleUtil.setColumnAlignment(table, SwingConstants.CENTER, 3);

        TableCellRenderer headerRenderer = table.getTableHeader().getDefaultRenderer();
        assertEquals(SwingConstants.LEFT, headerAlign(headerRenderer, table, 0));
        assertEquals(SwingConstants.CENTER, headerAlign(headerRenderer, table, 1));
        assertEquals(SwingConstants.RIGHT, headerAlign(headerRenderer, table, 2));
        assertEquals(SwingConstants.CENTER, headerAlign(headerRenderer, table, 3));
    }

    @Test
    void formInputUtilBindsLabelsAndEnforcesDeterministicFocusOrder() {
        JPanel form = new JPanel();
        JLabel lbCode = new JLabel("Kode");
        JTextField txtCode = new JTextField();
        JLabel lbWeight = new JLabel("Bobot");
        JSpinner spWeight = new JSpinner(new SpinnerNumberModel(20, 1, 100, 1));
        JButton btnSave = new JButton("Simpan");
        JButton btnCancel = new JButton("Batal");

        form.add(FormInputUtil.bindFieldLabel(lbCode, txtCode));
        form.add(txtCode);
        form.add(FormInputUtil.bindFieldLabel(lbWeight, spWeight));
        form.add(spWeight);
        form.add(btnSave);
        form.add(btnCancel);

        assertEquals(txtCode, lbCode.getLabelFor());
        assertEquals(spWeight, lbWeight.getLabelFor());

        FormInputUtil.configureFocusOrder(form, txtCode, spWeight, btnSave, btnCancel);
        FocusTraversalPolicy policy = form.getFocusTraversalPolicy();
        Component spinnerEditorField = ((JSpinner.DefaultEditor) spWeight.getEditor()).getTextField();
        assertEquals(txtCode, policy.getFirstComponent(form));
        assertEquals(spinnerEditorField, policy.getComponentAfter(form, txtCode));
        assertEquals(btnSave, policy.getComponentAfter(form, spinnerEditorField));
        assertEquals(btnCancel, policy.getComponentAfter(form, btnSave));
        assertEquals(txtCode, policy.getComponentAfter(form, btnCancel));
        assertEquals(btnCancel, policy.getComponentBefore(form, txtCode));
    }

    @Test
    void sidebarPanelExposesSplitIterasi2MenusWithoutVersionFooter() throws Exception {
        try {
            SessionContext.setCurrentUser(new User(1L, "admin", "Admin Hotel", "", Role.ADMIN, true, Instant.now()));
            SwingUtilities.invokeAndWait(() -> {
                SidebarPanel adminSidebar = new SidebarPanel();
                List<String> buttonTexts = new ArrayList<>();
                List<String> labelTexts = new ArrayList<>();
                collectTexts(adminSidebar, buttonTexts, labelTexts);

                assertTrue(buttonTexts.contains("Kriteria & Bobot"));
                assertTrue(buttonTexts.contains("Periode Evaluasi"));
                assertTrue(buttonTexts.contains("Perbandingan Periode"));
                assertTrue(buttonTexts.contains("Laporan Resmi (PDF)"));
                assertTrue(labelTexts.stream().noneMatch(t -> t.contains("Version") || t.contains("v1.0.0")),
                        "Sidebar tidak boleh lagi menampilkan footer versi (EV-09)");
            });
        } finally {
            SessionContext.clear();
        }
    }

    private static int headerAlign(TableCellRenderer headerRenderer, JTable table, int colIdx) {
        Component c = headerRenderer.getTableCellRendererComponent(
                table, table.getColumnName(colIdx), false, false, -1, colIdx);
        return ((JLabel) c).getHorizontalAlignment();
    }

    private static void collectTexts(Container root, List<String> buttons, List<String> labels) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && b.getText() != null) {
                buttons.add(b.getText());
            } else if (c instanceof JLabel l && l.getText() != null) {
                labels.add(l.getText());
            }
            if (c instanceof Container child) {
                collectTexts(child, buttons, labels);
            }
        }
    }
}
