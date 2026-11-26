package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppException;
import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Dialog tambah / ubah akun pengguna oleh ADMIN.
 */
public class UserDialog extends JPanel {

    private final User editing;
    private final Runnable onSaved;

    private JTextField txtUsername;
    private JTextField txtFullName;
    private JComboBox<Role> cbxRole;
    private JPasswordField txtPassword;
    private JCheckBox chkActive;

    public static void showDialog(User editing, Runnable onSaved) {
        UserDialog content = new UserDialog(editing, onSaved);
        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        String title = editing == null ? "Tambah Akun Pengguna" : "Ubah Pengguna: " + editing.getUsername();
        ModalDialog.showModal(NavigationManager.getMainFrame(), new ModalBorder(content, title), option);
    }

    private UserDialog(User editing, Runnable onSaved) {
        this.editing = editing;
        this.onSaved = onSaved;
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap, insets 8 30 14 30, width 440", "[fill]", "[]6[]10[]6[]10[]6[]10[]14[]"));

        JLabel lbUsername = new JLabel("Username");
        txtUsername = new JTextField();
        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Minimal 3 karakter, tanpa spasi");

        JLabel lbFullName = new JLabel("Nama Lengkap");
        txtFullName = new JTextField();
        txtFullName.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Duty Manager Hotel");

        JLabel lbRole = new JLabel("Peran (Role)");
        cbxRole = new JComboBox<>(Role.values());

        add(lbUsername);
        add(txtUsername, "h 34!");
        add(lbFullName);
        add(txtFullName, "h 34!");
        add(lbRole);
        add(cbxRole, "h 34!");

        if (editing == null) {
            JLabel lbPass = new JLabel("Kata Sandi Awal (min. 6 karakter)");
            txtPassword = new JPasswordField();
            txtPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");
            add(lbPass);
            add(txtPassword, "h 34!");
        } else {
            txtUsername.setText(editing.getUsername());
            txtUsername.setEditable(false);
            txtFullName.setText(editing.getFullName());
            cbxRole.setSelectedItem(editing.getRole());

            chkActive = new JCheckBox("Akun aktif (dapat masuk ke aplikasi)");
            chkActive.setSelected(editing.isActive());
            add(chkActive);
        }

        JPanel actions = new JPanel(new MigLayout("insets 0", "push[][]"));
        actions.setOpaque(false);
        JButton btnCancel = new JButton("Batal");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Simpan");
        btnSave.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnSave.addActionListener(e -> save());
        FormInputUtil.bindEnterKey(this::save, txtUsername, txtFullName, txtPassword);

        actions.add(btnCancel, "h 34!");
        actions.add(btnSave, "h 34!");
        add(actions, "growx");
    }

    private void save() {
        String username = txtUsername.getText().trim();
        String fullName = txtFullName.getText().trim();
        Role role = (Role) cbxRole.getSelectedItem();

        try {
            var userService = ServiceRegistry.get().userService();
            if (editing == null) {
                String password = new String(txtPassword.getPassword());
                userService.createUser(username, fullName, password, role);
            } else {
                userService.updateUser(editing.getId(), fullName, role, chkActive.isSelected());
            }
            ModalDialog.closeAllModal();
            if (onSaved != null) {
                onSaved.run();
            }
            Toast.show(NavigationManager.getMainFrame(), Toast.Type.SUCCESS,
                    "Data akun pengguna berhasil disimpan.", AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }
}
