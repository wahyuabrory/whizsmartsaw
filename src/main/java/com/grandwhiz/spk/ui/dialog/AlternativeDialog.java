package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppException;
import java.awt.Color;
import javax.swing.JButton;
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
 * Dialog tambah / ubah alternatif layanan hotel.
 */
public class AlternativeDialog extends JPanel {

    private final ServiceAlternative editing;
    private final Runnable onSaved;

    private JTextField txtCode;
    private JTextField txtName;
    private JTextArea txtDescription;

    public static void showDialog(ServiceAlternative editing, Runnable onSaved) {
        AlternativeDialog content = new AlternativeDialog(editing, onSaved);
        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        String title = editing == null ? "Tambah Alternatif Layanan" : "Ubah Alternatif " + editing.getCode();
        ModalDialog.showModal(NavigationManager.getMainFrame(), new ModalBorder(content, title), option);
    }

    private AlternativeDialog(ServiceAlternative editing, Runnable onSaved) {
        this.editing = editing;
        this.onSaved = onSaved;
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap, insets 8 30 14 30, width 460", "[fill]", "[]6[]10[]6[]10[]6[]16[]"));

        JLabel lbCode = new JLabel("Kode Layanan (mis. A7)");
        txtCode = new JTextField();
        txtCode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: A7");

        JLabel lbName = new JLabel("Nama Unit Layanan Hotel");
        txtName = new JTextField();
        txtName.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Pelayanan Valet & Parkir");

        JLabel lbDesc = new JLabel("Deskripsi Cakupan Layanan");
        txtDescription = new JTextArea(3, 30);
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        JScrollPane scrollDesc = new JScrollPane(txtDescription);

        if (editing != null) {
            txtCode.setText(editing.getCode());
            txtName.setText(editing.getName());
            txtDescription.setText(editing.getDescription() != null ? editing.getDescription() : "");
        }

        JPanel actions = new JPanel(new MigLayout("insets 0", "push[][]"));
        actions.setOpaque(false);

        JButton btnCancel = new JButton("Batal");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Simpan");
        btnSave.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnSave.addActionListener(e -> save());
        FormInputUtil.bindEnterKey(this::save, txtCode, txtName);

        actions.add(btnCancel, "h 34!");
        actions.add(btnSave, "h 34!");

        add(lbCode);
        add(txtCode, "h 34!");
        add(lbName);
        add(txtName, "h 34!");
        add(lbDesc);
        add(scrollDesc, "h 72!");
        add(actions, "growx");
    }

    private void save() {
        txtCode.putClientProperty(FlatClientProperties.OUTLINE, null);
        txtName.putClientProperty(FlatClientProperties.OUTLINE, null);

        String code = txtCode.getText().trim();
        String name = txtName.getText().trim();
        String desc = txtDescription.getText().trim();

        if (code.isEmpty()) {
            txtCode.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            Toast.show(this, Toast.Type.WARNING, "Kode layanan wajib diisi.", AlertUtils.getOptionAlert());
            return;
        }
        if (name.isEmpty()) {
            txtName.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            Toast.show(this, Toast.Type.WARNING, "Nama layanan wajib diisi.", AlertUtils.getOptionAlert());
            return;
        }

        try {
            var service = ServiceRegistry.get().masterDataService();
            if (editing == null) {
                service.createAlternative(code, name, desc);
            } else {
                service.updateAlternative(editing.getId(), code, name, desc);
            }
            ModalDialog.closeAllModal();
            if (onSaved != null) {
                onSaved.run();
            }
            Toast.show(NavigationManager.getMainFrame(), Toast.Type.SUCCESS,
                    "Data alternatif layanan berhasil disimpan.", AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }
}
