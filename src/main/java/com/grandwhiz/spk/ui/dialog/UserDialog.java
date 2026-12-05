package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppException;
import java.awt.Dimension;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Dialog Tambah / Ubah akun pengguna oleh Admin.
 */
public class UserDialog extends JPanel {

    private final User editing;
    private final Runnable onSaved;

    private final JTextField txtUsername = new JTextField();
    private final JTextField txtFullName = new JTextField();
    private final JComboBox<Role> cbxRole = new JComboBox<>(Role.values());
    private JPasswordField txtPassword;
    private JCheckBox chkActive;

    public static void showDialog(User editing, Runnable onSaved) {
        UserDialog content = new UserDialog(editing, onSaved);
        String title = editing == null ? "Tambah Akun Pengguna" : "Ubah Pengguna: " + editing.username();
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new ModalBorder(content, title, ModalBorder.DEFAULT_OPTION, null),
                AlertUtils.defaultOption());
    }

    private UserDialog(User editing, Runnable onSaved) {
        this.editing = editing;
        this.onSaved = onSaved;
        setBackground(ThemePalette.SURFACE);
        setLayout(new MigLayout("fillx, wrap, insets 10 28 14 28, width 430", "[fill]", "[]6[]10[]6[]10[]6[]10[]14[]"));

        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Minimal 3 karakter, tanpa spasi");
        txtUsername.setPreferredSize(new Dimension(0, 34));
        txtFullName.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Operations Manager Hotel");
        txtFullName.setPreferredSize(new Dimension(0, 34));
        cbxRole.setPreferredSize(new Dimension(0, 34));

        add(FormInputUtil.bindFieldLabel(new JLabel("Username"), txtUsername));
        add(txtUsername);
        add(FormInputUtil.bindFieldLabel(new JLabel("Nama Lengkap"), txtFullName));
        add(txtFullName);
        add(FormInputUtil.bindFieldLabel(new JLabel("Peran (Role)"), cbxRole));
        add(cbxRole);

        if (editing == null) {
            txtPassword = new JPasswordField();
            txtPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");
            txtPassword.setPreferredSize(new Dimension(0, 34));
            add(FormInputUtil.bindFieldLabel(new JLabel("Kata Sandi Awal (min. 6 karakter)"), txtPassword));
            add(txtPassword);
        } else {
            txtUsername.setText(editing.username());
            txtUsername.setEditable(false);
            txtFullName.setText(editing.fullName());
            cbxRole.setSelectedItem(editing.role());
            chkActive = new JCheckBox("Akun aktif (dapat masuk ke aplikasi)");
            chkActive.setSelected(editing.active());
            chkActive.setOpaque(false);
            add(chkActive);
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
        btnSave.addActionListener(e -> save());
        FormInputUtil.bindEnterKey(this::save, txtUsername, txtFullName, txtPassword);

        actions.add(new JLabel(), "growx");
        actions.add(btnCancel);
        actions.add(btnSave);
        add(actions, "growx");

        if (editing == null) {
            FormInputUtil.configureFocusOrder(this, txtUsername, txtFullName, cbxRole, txtPassword, btnSave, btnCancel);
        } else {
            FormInputUtil.configureFocusOrder(this, txtFullName, cbxRole, chkActive, btnSave, btnCancel);
        }
    }

    private void save() {
        try {
            Role role = (Role) cbxRole.getSelectedItem();
            if (editing == null) {
                ServiceRegistry.getInstance().getUserService().createUser(
                        txtUsername.getText(),
                        txtFullName.getText(),
                        new String(txtPassword.getPassword()),
                        role);
                AlertUtils.toastSuccess(NavigationManager.getMainFrame(), "Pengguna baru berhasil dibuat.");
            } else {
                ServiceRegistry.getInstance().getUserService().updateUser(
                        editing.id(),
                        txtFullName.getText(),
                        role,
                        chkActive.isSelected());
                AlertUtils.toastSuccess(NavigationManager.getMainFrame(), "Data pengguna berhasil diperbarui.");
            }
            ModalDialog.closeAllModal();
            if (onSaved != null) {
                onSaved.run();
            }
        } catch (AppException ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }
}
