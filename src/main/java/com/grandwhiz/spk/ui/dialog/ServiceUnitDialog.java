package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.RoundedStyleUtil;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JButton;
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
 * Dialog modal Tambah / Ubah Unit Pelayanan sesuai wireframe Gambar 4.12.
 */
public class ServiceUnitDialog extends JPanel {

    private final JTextField txtCode = new JTextField();
    private final JSpinner spOrder;
    private final JTextField txtName = new JTextField();
    private final JTextArea txtDesc = new JTextArea(3, 30);

    public ServiceUnitDialog(ServiceUnit existing, int defaultOrder, Runnable onSaved) {
        setLayout(new MigLayout("wrap 2, fillx, insets 14 24 14 24", "[grow][120!]", "[]4[]10[]4[]10[]4[]12[]14[]"));
        setBackground(ThemePalette.SURFACE);

        spOrder = new JSpinner(new SpinnerNumberModel(existing != null ? existing.sortOrder() : defaultOrder, 1, 99, 1));

        add(FormInputUtil.bindFieldLabel(boldLabel("Kode Unit"), txtCode), "");
        add(FormInputUtil.bindFieldLabel(boldLabel("Urutan Tampil"), spOrder), "");

        txtCode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "A1..An");
        txtCode.setPreferredSize(new Dimension(180, 34));
        spOrder.setPreferredSize(new Dimension(110, 34));
        add(txtCode, "growx");
        add(spOrder, "growx");

        add(FormInputUtil.bindFieldLabel(boldLabel("Nama Unit Pelayanan Hotel"), txtName), "span 2");
        txtName.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Pelayanan Concierge & Bellboy");
        txtName.setPreferredSize(new Dimension(380, 34));
        add(txtName, "span 2, growx");

        add(FormInputUtil.bindFieldLabel(boldLabel("Deskripsi Singkat"), txtDesc), "span 2");
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(txtDesc);
        scroll.setPreferredSize(new Dimension(380, 74));
        RoundedStyleUtil.styleScrollBorder(scroll, ThemePalette.BORDER_STRONG);
        add(scroll, "span 2, growx");

        JPanel infoBox = new JPanel(new MigLayout("wrap, fillx, insets 10 12 10 12", "[grow]", "[]2[]"));
        RoundedStyleUtil.styleSubtleBox(infoBox, ThemePalette.BLUE_SUBTLE_BG, ThemePalette.BORDER_STRONG);
        JLabel lbInfoTitle = new JLabel("Keterkaitan Kriteria Penilaian:");
        lbInfoTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbInfoTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");
        JLabel lbInfoSub = new JLabel("Seluruh butir aspek kriteria aktif otomatis disiapkan pada Tab 2 untuk unit ini.");
        lbInfoSub.setForeground(ThemePalette.TEXT_SECONDARY);
        lbInfoSub.putClientProperty(FlatClientProperties.STYLE, "font:11");
        infoBox.add(lbInfoTitle);
        infoBox.add(lbInfoSub);
        add(infoBox, "span 2, growx");

        if (existing != null) {
            txtCode.setText(existing.code());
            txtName.setText(existing.name());
            txtDesc.setText(existing.description());
        }

        JPanel actions = new JPanel(new MigLayout("insets 0", "[grow][pref!]8[pref!]", "[]"));
        actions.setOpaque(false);
        JButton btnCancel = new JButton("Batal");
        btnCancel.setIcon(SvgIconUtil.navy("cancel.svg", 14));
        btnCancel.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:10");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Simpan");
        btnSave.setIcon(SvgIconUtil.white("save_white.svg", 14));
        btnSave.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:10;borderWidth:0");
        Runnable saveAction = () -> {
            try {
                if (existing == null) {
                    ServiceRegistry.getInstance().getMasterDataService().createUnit(
                            txtCode.getText(), txtName.getText(), txtDesc.getText(), (Integer) spOrder.getValue());
                    AlertUtils.toastSuccess(this, "Unit pelayanan baru & butir aspek kriteria aktif berhasil ditambahkan.");
                } else {
                    ServiceRegistry.getInstance().getMasterDataService().updateUnit(
                            existing.id(), txtCode.getText(), txtName.getText(), txtDesc.getText(), (Integer) spOrder.getValue());
                    AlertUtils.toastSuccess(this, "Unit pelayanan " + txtCode.getText().trim().toUpperCase() + " berhasil diperbarui.");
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
        add(actions, "span 2, growx");

        FormInputUtil.configureFocusOrder(this, txtCode, spOrder, txtName, txtDesc, btnSave, btnCancel);
    }

    private static JLabel boldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(ThemePalette.TEXT_PRIMARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return l;
    }
}
