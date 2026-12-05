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
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import net.miginfocom.swing.MigLayout;

/**
 * Halaman ubah kata sandi pribadi untuk peran Admin dan Manajer.
 */
public class ChangePasswordPanel extends BaseForm {

    private final JLabel lbUserIdentity = new JLabel("-");
    private final JPasswordField txtOldPassword = new JPasswordField();
    private final JPasswordField txtNewPassword = new JPasswordField();
    private final JPasswordField txtConfirmPassword = new JPasswordField();

    public ChangePasswordPanel() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 16 14 16", "[fill]", "[pref!]16[grow]"));

        add(new PageHeaderPanel("Ubah Kata Sandi", "OTHER > Ubah Password", "password.svg"), "growx");

        JPanel formCard = new JPanel(new MigLayout("wrap, insets 24 28 24 28", "[420!,fill]", "[]14[]6[]12[]6[]12[]6[]18[]"));
        formCard.setBackground(ThemePalette.SURFACE);
        formCard.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        formCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        lbUserIdentity.setForeground(ThemePalette.ACCENT_NAVY);
        lbUserIdentity.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        txtOldPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");
        txtNewPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");
        txtConfirmPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true;showCapsLock:true");

        JButton btnSave = new JButton("Simpan Kata Sandi Baru", SvgIconUtil.white("save_white.svg", 14));
        btnSave.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 13;arc:8;borderWidth:0");
        btnSave.addActionListener(e -> submit());
        FormInputUtil.bindEnterKey(this::submit, txtOldPassword, txtNewPassword, txtConfirmPassword);

        formCard.add(lbUserIdentity);
        formCard.add(FormInputUtil.bindFieldLabel(new JLabel("Kata Sandi Saat Ini"), txtOldPassword));
        formCard.add(txtOldPassword, "h 36!");
        formCard.add(FormInputUtil.bindFieldLabel(new JLabel("Kata Sandi Baru (min. 6 karakter)"), txtNewPassword));
        formCard.add(txtNewPassword, "h 36!");
        formCard.add(FormInputUtil.bindFieldLabel(new JLabel("Konfirmasi Kata Sandi Baru"), txtConfirmPassword));
        formCard.add(txtConfirmPassword, "h 36!");
        formCard.add(btnSave, "h 38!");

        FormInputUtil.configureFocusOrder(this, txtOldPassword, txtNewPassword, txtConfirmPassword, btnSave);

        JPanel centerWrapper = new JPanel(new MigLayout("fillx, insets 0", "[center]", "[]"));
        centerWrapper.setOpaque(false);
        centerWrapper.add(formCard);
        add(centerWrapper, "growx");
    }

    @Override
    public void formOpen() {
        User current = SessionContext.getCurrentUser();
        if (current != null) {
            lbUserIdentity.setText(current.fullName() + " (" + current.username() + " - " + current.getRoleLabel() + ")");
        }
        txtOldPassword.setText("");
        txtNewPassword.setText("");
        txtConfirmPassword.setText("");
    }

    private void submit() {
        try {
            ServiceRegistry.getInstance().getAuthService().changeOwnPassword(
                    new String(txtOldPassword.getPassword()),
                    new String(txtNewPassword.getPassword()),
                    new String(txtConfirmPassword.getPassword()));
            AlertUtils.toastSuccess(this, "Kata sandi Anda berhasil diperbarui.");
            txtOldPassword.setText("");
            txtNewPassword.setText("");
            txtConfirmPassword.setText("");
        } catch (AppException ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }
}
