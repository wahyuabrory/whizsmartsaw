package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppException;
import java.awt.Color;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Dialog tambah / ubah kriteria SERVQUAL dan bobot SMART.
 */
public class CriterionDialog extends JPanel {

    private final Criterion editing;
    private final Runnable onSaved;

    private JTextField txtCode;
    private JTextField txtName;
    private JComboBox<CriterionType> cbxType;
    private JTextField txtWeight;
    private JTextArea txtDescription;

    public static void showDialog(Criterion editing, Runnable onSaved) {
        CriterionDialog content = new CriterionDialog(editing, onSaved);
        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        String title = editing == null ? "Tambah Kriteria SERVQUAL" : "Ubah Kriteria " + editing.getCode();
        ModalDialog.showModal(NavigationManager.getMainFrame(), new ModalBorder(content, title), option);
    }

    private CriterionDialog(Criterion editing, Runnable onSaved) {
        this.editing = editing;
        this.onSaved = onSaved;
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap, insets 8 30 14 30, width 460", "[fill]", "[]6[]10[]6[]10[]6[]10[]6[]10[]6[]16[]"));

        JLabel lbCode = new JLabel("Kode Kriteria (mis. C6)");
        txtCode = new JTextField();
        txtCode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: C6");

        JLabel lbName = new JLabel("Nama Dimensi / Kriteria");
        txtName = new JTextField();
        txtName.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Hospitality Experience");

        JLabel lbType = new JLabel("Tipe Kriteria");
        cbxType = new JComboBox<>(CriterionType.values());

        JLabel lbWeight = new JLabel("Bobot Kepentingan SMART (1 - 100)");
        txtWeight = new JTextField("20");
        txtWeight.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Angka 1 sampai 100");

        JLabel lbDesc = new JLabel("Deskripsi Singkat");
        txtDescription = new JTextArea(3, 30);
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        JScrollPane scrollDesc = new JScrollPane(txtDescription);

        if (editing != null) {
            txtCode.setText(editing.getCode());
            txtCode.setEditable(false);
            txtName.setText(editing.getName());
            cbxType.setSelectedItem(editing.getType());
            txtWeight.setText(String.valueOf(editing.getRawWeight()));
            txtDescription.setText(editing.getDescription() != null ? editing.getDescription() : "");
        }

        JPanel actions = new JPanel(new MigLayout("insets 0", "push[][]"));
        actions.setOpaque(false);

        JButton btnCancel = new JButton("Batal");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Simpan");
        btnSave.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnSave.addActionListener(e -> save());
        FormInputUtil.bindEnterKey(this::save, txtCode, txtName, txtWeight);

        actions.add(btnCancel, "h 34!");
        actions.add(btnSave, "h 34!");

        add(lbCode);
        add(txtCode, "h 34!");
        add(lbName);
        add(txtName, "h 34!");
        add(lbType);
        add(cbxType, "h 34!");
        add(lbWeight);
        add(txtWeight, "h 34!");
        add(lbDesc);
        add(scrollDesc, "h 72!");
        add(actions, "growx");
    }

    private void save() {
        txtCode.putClientProperty(FlatClientProperties.OUTLINE, null);
        txtName.putClientProperty(FlatClientProperties.OUTLINE, null);
        txtWeight.putClientProperty(FlatClientProperties.OUTLINE, null);

        String code = txtCode.getText().trim();
        String name = txtName.getText().trim();
        String weightStr = txtWeight.getText().trim().replace(',', '.');
        String desc = txtDescription.getText().trim();
        CriterionType type = (CriterionType) cbxType.getSelectedItem();

        if (code.isEmpty()) {
            markError(txtCode, "Kode kriteria wajib diisi.");
            return;
        }
        if (name.isEmpty()) {
            markError(txtName, "Nama kriteria wajib diisi.");
            return;
        }

        double weight;
        try {
            weight = Double.parseDouble(weightStr);
        } catch (NumberFormatException ex) {
            markError(txtWeight, "Bobot harus berupa angka antara 1 sampai 100.");
            return;
        }

        try {
            var service = ServiceRegistry.get().masterDataService();
            if (editing == null) {
                service.createCriterion(code, name, desc, type, weight);
            } else {
                List<Criterion> all = service.listAllCriteria();
                for (Criterion c : all) {
                    if (c.getId() == editing.getId()) {
                        c.setName(name);
                        c.setDescription(desc);
                        c.setType(type);
                        c.setRawWeight(weight);
                        break;
                    }
                }
                service.updateCriteriaWeightsAndTypes(all);
            }
            ModalDialog.closeAllModal();
            if (onSaved != null) {
                onSaved.run();
            }
            Toast.show(NavigationManager.getMainFrame(), Toast.Type.SUCCESS,
                    "Data kriteria berhasil disimpan.", AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void markError(JTextField field, String message) {
        field.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
        field.requestFocusInWindow();
        field.setForeground(ThemePalette.TEXT_PRIMARY);
        Toast.show(this, Toast.Type.WARNING, message, AlertUtils.getOptionAlert());
    }
}
