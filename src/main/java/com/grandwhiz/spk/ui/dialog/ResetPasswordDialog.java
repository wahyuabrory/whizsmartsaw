package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Dialog reset kata sandi akun oleh Admin.
 */
public class ResetPasswordDialog extends JPanel {

    private final User targetUser;
    private final JPasswordField txtNewPassword = new JPasswordField();
    private final JPasswordField txtConfirmPassword = new JPasswordField();

    public static void showDialog(User targetUser) {
        ResetPasswordDialog content = new ResetPasswordDialog(targetUser);
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new ModalBorder(content, "Reset Kata Sandi: " + targetUser.username(), ModalBorder.DEFAULT_OPTION, null),
                AlertUtils.defaultOption());
    }

    private ResetPasswordDialog(User targetUser) {
        this.targetUser = targetUser;
        setBackground(ThemePalette.SURFACE);
        setLayout(new MigLayout("fillx, wrap, insets 10 28 14 28, width 410", "[fill]", "[]8[]6[]10[]6[]16[]"));

        txtNewPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");
        txtNewPassword.setPreferredSize(new Dimension(0, 34));
        txtConfirmPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");
        txtConfirmPassword.setPreferredSize(new Dimension(0, 34));

        JPanel actions = new JPanel(new MigLayout("insets 0", "[grow][pref!]8[pref!]", "[]"));
        actions.setOpaque(false);
        JButton btnCancel = new JButton("Batal", SvgIconUtil.navy("cancel.svg", 14));
        btnCancel.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:10");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Reset Kata Sandi", SvgIconUtil.white("save_white.svg", 14));
        btnSave.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:10;borderWidth:0");
        btnSave.addActionListener(e -> save());
        FormInputUtil.bindEnterKey(this::save, txtNewPassword, txtConfirmPassword);

        actions.add(new JLabel(), "growx");
        actions.add(btnCancel);
        actions.add(btnSave);

        add(new JLabel("Masukkan kata sandi baru untuk akun " + targetUser.fullName() + ":"));
        add(FormInputUtil.bindFieldLabel(new JLabel("Kata Sandi Baru (min. 6 karakter)"), txtNewPassword));
        add(txtNewPassword);
        add(FormInputUtil.bindFieldLabel(new JLabel("Konfirmasi Kata Sandi Baru"), txtConfirmPassword));
        add(txtConfirmPassword);
        add(actions, "growx");

        FormInputUtil.configureFocusOrder(this, txtNewPassword, txtConfirmPassword, btnSave, btnCancel);
    }

    private void save() {
        String newPass = new String(txtNewPassword.getPassword());
        String confirmPass = new String(txtConfirmPassword.getPassword());
        if (!newPass.equals(confirmPass)) {
            AlertUtils.toastError(this, "Konfirmasi kata sandi tidak cocok.");
            return;
        }
        try {
            ServiceRegistry.getInstance().getUserService().resetPassword(targetUser.id(), newPass);
            ModalDialog.closeAllModal();
            AlertUtils.toastSuccess(NavigationManager.getMainFrame(),
                    "Kata sandi akun '" + targetUser.username() + "' berhasil direset.");
        } catch (AppException ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }
}
