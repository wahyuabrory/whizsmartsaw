package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.util.AppException;
import com.grandwhiz.spk.util.SessionContext;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import net.miginfocom.swing.MigLayout;
import raven.modal.Toast;

/**
 * Halaman ubah kata sandi pribadi untuk pengguna ADMIN maupun MANAJER (F1).
 */
public class ChangePasswordPanel extends BaseForm {

    private JLabel lbUserIdentity;
    private JPasswordField txtOldPassword;
    private JPasswordField txtNewPassword;
    private JPasswordField txtConfirmPassword;

    public ChangePasswordPanel() {
        init();
    }

    @Override
    public void formOpen() {
        super.formOpen();
        User current = SessionContext.getCurrentUser();
        if (current != null) {
            lbUserIdentity.setText(current.getFullName() + " (" + current.getUsername() + " — " + current.getRole().getCode() + ")");
        }
        clearFields();
    }

    private void init() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]16[grow]"));

        add(new PageHeaderPanel("password.svg", "Ubah Kata Sandi", "OTHER > Ubah Password"));

        JPanel formCard = new JPanel(new MigLayout("wrap, insets 24 28 24 28", "[420!,fill]", "[]14[]6[]12[]6[]12[]6[]18[]"));
        formCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        lbUserIdentity = new JLabel("-");
        lbUserIdentity.setForeground(ThemePalette.ACCENT_NAVY);
        lbUserIdentity.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        JLabel lbOld = new JLabel("Kata Sandi Saat Ini");
        txtOldPassword = new JPasswordField();
        txtOldPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");

        JLabel lbNew = new JLabel("Kata Sandi Baru (min. 6 karakter)");
        txtNewPassword = new JPasswordField();
        txtNewPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");

        JLabel lbConfirm = new JLabel("Konfirmasi Kata Sandi Baru");
        txtConfirmPassword = new JPasswordField();
        txtConfirmPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");

        JButton btnSave = new JButton("Simpan Kata Sandi Baru", SvgIconUtil.icon("save_white.svg", 0.7f));
        btnSave.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 13");
        btnSave.addActionListener(e -> submit());
        FormInputUtil.bindEnterKey(this::submit, txtOldPassword, txtNewPassword, txtConfirmPassword);

        formCard.add(lbUserIdentity);
        formCard.add(lbOld);
        formCard.add(txtOldPassword, "h 36!");
        formCard.add(lbNew);
        formCard.add(txtNewPassword, "h 36!");
        formCard.add(lbConfirm);
        formCard.add(txtConfirmPassword, "h 36!");
        formCard.add(btnSave, "h 38!");

        JPanel centerWrapper = new JPanel(new MigLayout("fillx, insets 0", "[center]", "[]"));
        centerWrapper.setOpaque(false);
        centerWrapper.add(formCard);

        add(centerWrapper, "growx");
    }

    private void submit() {
        String oldPass = new String(txtOldPassword.getPassword());
        String newPass = new String(txtNewPassword.getPassword());
        String confirmPass = new String(txtConfirmPassword.getPassword());

        if (!newPass.equals(confirmPass)) {
            Toast.show(this, Toast.Type.WARNING, "Konfirmasi kata sandi baru tidak cocok.", AlertUtils.getOptionAlert());
            return;
        }
        try {
            ServiceRegistry.get().userService().changeOwnPassword(oldPass, newPass);
            clearFields();
            Toast.show(this, Toast.Type.SUCCESS, "Kata sandi Anda berhasil diperbarui.", AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void clearFields() {
        txtOldPassword.setText("");
        txtNewPassword.setText("");
        txtConfirmPassword.setText("");
    }
}
