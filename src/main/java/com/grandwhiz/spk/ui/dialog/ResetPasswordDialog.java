package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.model.User;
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
import javax.swing.JPasswordField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Dialog reset kata sandi pengguna oleh ADMIN.
 */
public class ResetPasswordDialog extends JPanel {

    private final User targetUser;
    private JPasswordField txtNewPassword;
    private JPasswordField txtConfirmPassword;

    public static void showDialog(User targetUser) {
        ResetPasswordDialog content = new ResetPasswordDialog(targetUser);
        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        ModalDialog.showModal(NavigationManager.getMainFrame(),
                new ModalBorder(content, "Reset Kata Sandi: " + targetUser.getUsername()), option);
    }

    private ResetPasswordDialog(User targetUser) {
        this.targetUser = targetUser;
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap, insets 8 30 14 30, width 420", "[fill]", "[]8[]6[]10[]6[]16[]"));

        JLabel lbInfo = new JLabel("Masukkan kata sandi baru untuk akun " + targetUser.getFullName() + ":");
        JLabel lbNew = new JLabel("Kata Sandi Baru (min. 6 karakter)");
        txtNewPassword = new JPasswordField();
        txtNewPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");

        JLabel lbConfirm = new JLabel("Konfirmasi Kata Sandi Baru");
        txtConfirmPassword = new JPasswordField();
        txtConfirmPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");

        JPanel actions = new JPanel(new MigLayout("insets 0", "push[][]"));
        actions.setOpaque(false);

        JButton btnCancel = new JButton("Batal");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Reset Kata Sandi");
        btnSave.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnSave.addActionListener(e -> save());
        FormInputUtil.bindEnterKey(this::save, txtNewPassword, txtConfirmPassword);

        actions.add(btnCancel, "h 34!");
        actions.add(btnSave, "h 34!");

        add(lbInfo);
        add(lbNew);
        add(txtNewPassword, "h 34!");
        add(lbConfirm);
        add(txtConfirmPassword, "h 34!");
        add(actions, "growx");
    }

    private void save() {
        String newPass = new String(txtNewPassword.getPassword());
        String confirmPass = new String(txtConfirmPassword.getPassword());
        if (!newPass.equals(confirmPass)) {
            Toast.show(this, Toast.Type.WARNING, "Konfirmasi kata sandi tidak cocok.", AlertUtils.getOptionAlert());
            return;
        }
        try {
            ServiceRegistry.get().userService().resetPassword(targetUser.getId(), newPass);
            ModalDialog.closeAllModal();
            Toast.show(NavigationManager.getMainFrame(), Toast.Type.SUCCESS,
                    "Kata sandi akun '" + targetUser.getUsername() + "' berhasil direset.",
                    AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }
}
