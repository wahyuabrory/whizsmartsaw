package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Dialog pengaturan bobot SMART per periode DRAFT beserta aksi Salin Bobot Bawaan (EV-01, EV-03, EV-08).
 */
public class PeriodWeightsDialog extends JPanel {

    private final EvaluationPeriod period;
    private final List<PeriodWeight> initialWeights;
    private final List<JSpinner> spinners = new ArrayList<>();
    private final List<JLabel> propLabels = new ArrayList<>();
    private final JLabel lbTotal = new JLabel("Total Proporsi = 1.0000");

    public PeriodWeightsDialog(EvaluationPeriod period, List<PeriodWeight> weights, Runnable onSaved) {
        this.period = period;
        this.initialWeights = weights == null ? List.of() : List.copyOf(weights);

        boolean editable = period != null && !period.isFinal();
        setLayout(new MigLayout("wrap, fillx, insets 14 22 14 22, width 560", "[grow]", "[pref!]10[pref!]10[pref!]12[pref!]"));
        setBackground(ThemePalette.SURFACE);

        JLabel lbHead = new JLabel("Periode: " + period.periodCode() + " - " + period.periodName() + " [" + period.status().getCode() + "]");
        lbHead.setForeground(ThemePalette.ACCENT_NAVY);
        lbHead.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");
        add(lbHead, "growx");

        JPanel listGrid = new JPanel(new MigLayout("wrap 4, fillx, insets 8 10 8 10", "[60!][grow][95!][90!, right]", "[]6"));
        listGrid.setBackground(ThemePalette.SURFACE);

        listGrid.add(headLbl("Kode"));
        listGrid.add(headLbl("Nama Kriteria"));
        listGrid.add(headLbl("Bobot (1-100)"));
        JLabel hProp = headLbl("Proporsi");
        hProp.setHorizontalAlignment(SwingConstants.RIGHT);
        listGrid.add(hProp, "growx");

        for (PeriodWeight pw : initialWeights) {
            JLabel lbCode = new JLabel(pw.criteriaCode());
            lbCode.setForeground(ThemePalette.ACCENT_NAVY);
            lbCode.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");

            JLabel lbName = new JLabel(pw.criteriaName() + " (" + pw.getAttributeLabel() + ")");
            lbName.setForeground(ThemePalette.TEXT_PRIMARY);
            lbName.putClientProperty(FlatClientProperties.STYLE, "font:12");

            int safeVal = Math.max(1, Math.min(100, pw.rawWeight()));
            JSpinner sp = new JSpinner(new SpinnerNumberModel(safeVal, 1, 100, 1));
            sp.setPreferredSize(new Dimension(88, 30));
            sp.setEnabled(editable);
            sp.addChangeListener(e -> recomputePreview());
            FormInputUtil.bindFieldLabel(lbName, sp);
            spinners.add(sp);

            JLabel lbProp = new JLabel(NumberFormatUtil.formatDecimal4(pw.normalizedWeight()), SwingConstants.RIGHT);
            lbProp.setForeground(ThemePalette.ACCENT_NAVY);
            lbProp.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
            propLabels.add(lbProp);

            listGrid.add(lbCode);
            listGrid.add(lbName, "wmin 0, growx");
            listGrid.add(sp);
            listGrid.add(lbProp, "growx");
        }

        JScrollPane spList = new JScrollPane(listGrid);
        spList.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));
        int desiredH = Math.min(280, Math.max(120, 44 + initialWeights.size() * 38));
        spList.setPreferredSize(new Dimension(516, desiredH));
        add(spList, "growx");

        JPanel totalStrip = new JPanel(new MigLayout("fillx, insets 8 12 8 12", "[grow]", "[center]"));
        totalStrip.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        totalStrip.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true));
        lbTotal.setForeground(ThemePalette.ACCENT_NAVY);
        lbTotal.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        totalStrip.add(lbTotal, "growx");
        add(totalStrip, "growx");

        JPanel actions = new JPanel(new MigLayout("insets 0", "[pref!][grow][pref!]8[pref!]", "[]"));
        actions.setOpaque(false);

        JButton btnCopyDefault = new JButton("Salin Bobot Bawaan", SvgIconUtil.navy("reset.svg", 14));
        btnCopyDefault.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8");
        btnCopyDefault.setEnabled(editable);
        btnCopyDefault.addActionListener(e -> fillFromDefaultCriteriaWeights());

        JButton btnCancel = new JButton(editable ? "Batal" : "Tutup", SvgIconUtil.navy("cancel.svg", 14));
        btnCancel.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Simpan Bobot", SvgIconUtil.white("save_white.svg", 14));
        btnSave.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0");
        btnSave.setVisible(editable);
        btnSave.addActionListener(e -> {
            try {
                int[] raw = new int[spinners.size()];
                for (int i = 0; i < spinners.size(); i++) {
                    raw[i] = ((Number) spinners.get(i).getValue()).intValue();
                }
                ServiceRegistry.getInstance().getEvaluationService().savePeriodWeights(period.id(), raw);
                ModalDialog.closeAllModal();
                AlertUtils.toastSuccess(this, "Bobot periode " + period.periodCode() + " berhasil disimpan.");
                if (onSaved != null) {
                    onSaved.run();
                }
            } catch (ValidationException ex) {
                AlertUtils.toastError(this, ex.getMessage());
            }
        });

        actions.add(btnCopyDefault);
        actions.add(new JLabel(), "growx");
        actions.add(btnCancel);
        actions.add(btnSave);
        add(actions, "growx");

        recomputePreview();

        List<Component> focusOrder = new ArrayList<>(spinners);
        focusOrder.add(btnCopyDefault);
        if (editable) {
            focusOrder.add(btnSave);
        }
        focusOrder.add(btnCancel);
        FormInputUtil.configureFocusOrder(this, focusOrder.toArray(Component[]::new));
    }

    private void fillFromDefaultCriteriaWeights() {
        List<ServqualCriterion> activeCriteria = ServiceRegistry.getInstance().getMasterDataService().listActiveCriteria();
        Map<Long, Integer> defaultMap = new LinkedHashMap<>();
        for (ServqualCriterion c : activeCriteria) {
            defaultMap.put(c.id(), c.defaultWeight());
        }
        for (int i = 0; i < initialWeights.size(); i++) {
            long cid = initialWeights.get(i).criteriaId();
            if (defaultMap.containsKey(cid)) {
                spinners.get(i).setValue(defaultMap.get(cid));
            }
        }
        recomputePreview();
        AlertUtils.toastSuccess(this, "Nilai spinner disalin dari bobot bawaan kriteria aktif. Klik Simpan Bobot untuk menyimpan.");
    }

    private void recomputePreview() {
        int sum = 0;
        int[] vals = new int[spinners.size()];
        for (int i = 0; i < spinners.size(); i++) {
            vals[i] = ((Number) spinners.get(i).getValue()).intValue();
            sum += vals[i];
        }
        double normSum = 0.0;
        for (int i = 0; i < vals.length; i++) {
            double p = sum > 0 ? ((double) vals[i] / (double) sum) : 0.0;
            normSum += p;
            propLabels.get(i).setText(NumberFormatUtil.formatDecimal4(p));
        }
        lbTotal.setText("Akumulasi Nilai Bobot = " + sum + " | Total Proporsi = " + NumberFormatUtil.formatDecimal4(normSum));
    }

    private static JLabel headLbl(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(ThemePalette.TEXT_SECONDARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");
        return l;
    }
}
