package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.RoundedStyleUtil;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Dimension;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Dialog modal Tambah / Ubah Kriteria Penilaian (EV-02, EV-03, EV-08) dengan alur fokus Tab terurut [1]..[6].
 */
public class CriteriaDialog extends JPanel {

    private static final class AttributeOption {
        private final String code;
        private final String label;

        private AttributeOption(String code, String label) {
            this.code = code;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final AttributeOption OPT_BENEFIT =
            new AttributeOption("BENEFIT", "Benefit (Semakin tinggi skor semakin baik)");
    private static final AttributeOption OPT_COST =
            new AttributeOption("COST", "Cost (Semakin rendah skor semakin baik)");

    private final JTextField txtCode = new JTextField();
    private final JSpinner spDefaultWeight;
    private final JSpinner spOrder;
    private final JTextField txtName = new JTextField();
    private final JComboBox<AttributeOption> cbAttribute = new JComboBox<>(new AttributeOption[]{OPT_BENEFIT, OPT_COST});
    private final JTextArea txtDesc = new JTextArea(3, 30);

    public CriteriaDialog(ServqualCriterion existing, int defaultOrder, Runnable onSaved) {
        setLayout(new MigLayout("wrap 3, fillx, insets 14 24 14 24, width 480", "[grow][130!][110!]", "[]4[]10[]4[]10[]4[]10[]4[]14[]"));
        setBackground(ThemePalette.SURFACE);

        spDefaultWeight = new JSpinner(new SpinnerNumberModel(existing != null ? existing.defaultWeight() : 50, 1, 100, 1));
        spOrder = new JSpinner(new SpinnerNumberModel(existing != null ? existing.sortOrder() : defaultOrder, 1, 99, 1));

        JLabel lblCode = boldLabel("Kode Kriteria");
        JLabel lblWeight = boldLabel("Bobot Bawaan (1-100)");
        JLabel lblOrder = boldLabel("Urutan");
        add(FormInputUtil.bindFieldLabel(lblCode, txtCode));
        add(FormInputUtil.bindFieldLabel(lblWeight, spDefaultWeight));
        add(FormInputUtil.bindFieldLabel(lblOrder, spOrder));

        txtCode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "C1..C9");
        txtCode.setPreferredSize(new Dimension(160, 34));
        spDefaultWeight.setPreferredSize(new Dimension(120, 34));
        spOrder.setPreferredSize(new Dimension(100, 34));
        add(txtCode, "growx");
        add(spDefaultWeight, "growx");
        add(spOrder, "growx");

        JLabel lblName = boldLabel("Nama Kriteria Penilaian");
        add(FormInputUtil.bindFieldLabel(lblName, txtName), "span 3");
        txtName.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Tingkat Keluhan Tamu");
        txtName.setPreferredSize(new Dimension(420, 34));
        add(txtName, "span 3, growx");

        JLabel lblAttr = boldLabel("Sifat Kriteria (Attribute Type)");
        add(FormInputUtil.bindFieldLabel(lblAttr, cbAttribute), "span 3");
        cbAttribute.setPreferredSize(new Dimension(420, 34));
        add(cbAttribute, "span 3, growx");

        JLabel lblDesc = boldLabel("Deskripsi Singkat Kriteria");
        add(FormInputUtil.bindFieldLabel(lblDesc, txtDesc), "span 3");
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(txtDesc);
        scroll.setPreferredSize(new Dimension(420, 74));
        RoundedStyleUtil.styleScrollBorder(scroll, ThemePalette.BORDER_STRONG);
        add(scroll, "span 3, growx");

        if (existing != null) {
            txtCode.setText(existing.code());
            txtName.setText(existing.name());
            cbAttribute.setSelectedItem(existing.isCost() ? OPT_COST : OPT_BENEFIT);
            txtDesc.setText(existing.description());
        } else {
            cbAttribute.setSelectedItem(OPT_BENEFIT);
        }

        JPanel actions = new JPanel(new MigLayout("insets 0", "[grow][pref!]8[pref!]", "[]"));
        actions.setOpaque(false);
        JButton btnCancel = new JButton("Batal", SvgIconUtil.navy("cancel.svg", 14));
        btnCancel.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:10");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Simpan", SvgIconUtil.white("save_white.svg", 14));
        btnSave.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:10;borderWidth:0");

        Runnable saveAction = () -> {
            try {
                AttributeOption attr = (AttributeOption) cbAttribute.getSelectedItem();
                String attrCode = attr != null ? attr.code : "BENEFIT";
                int w = (Integer) spDefaultWeight.getValue();
                int order = (Integer) spOrder.getValue();
                if (existing == null) {
                    ServiceRegistry.getInstance().getMasterDataService().createCriterion(
                            txtCode.getText(), txtName.getText(), attrCode, w, order, txtDesc.getText());
                    AlertUtils.toastSuccess(this, "Kriteria baru berhasil ditambahkan & disinkronkan ke periode draf.");
                } else {
                    ServiceRegistry.getInstance().getMasterDataService().updateCriterion(
                            existing.id(), txtCode.getText(), txtName.getText(), attrCode, w, order, txtDesc.getText());
                    AlertUtils.toastSuccess(this, "Kriteria " + txtCode.getText().trim().toUpperCase() + " berhasil diperbarui.");
                }
                ModalDialog.closeAllModal();
                if (onSaved != null) {
                    onSaved.run();
                }
            } catch (ValidationException ex) {
                AlertUtils.toastError(this, ex.getMessage());
            }
        };

        btnSave.addActionListener(e -> saveAction.run());
        FormInputUtil.bindEnterKey(saveAction, txtCode, txtName);

        actions.add(new JLabel(), "growx");
        actions.add(btnCancel);
        actions.add(btnSave);
        add(actions, "span 3, growx");

        // Urutan Tab deterministik [1] Kode -> [2] Bobot Bawaan -> [3] Urutan -> [4] Nama -> [5] Sifat -> [6] Deskripsi -> Simpan/Batal
        FormInputUtil.configureFocusOrder(this, txtCode, spDefaultWeight, spOrder, txtName, cbAttribute, txtDesc, btnSave, btnCancel);
    }

    private static JLabel boldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(ThemePalette.TEXT_PRIMARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return l;
    }
}
