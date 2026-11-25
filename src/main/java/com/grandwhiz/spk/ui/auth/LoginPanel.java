package com.grandwhiz.spk.ui.auth;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.ui.AppResources;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.net.URL;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.extras.AvatarIcon;
import raven.modal.Toast;

/**
 * Layar autentikasi split-card bergaya whizps-dss (tanpa tautan registrasi publik).
 */
public class LoginPanel extends BaseForm {

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JButton btnLogin;

    public LoginPanel() {
        init();
        registerEnterKeyListeners();
    }

    private void init() {
        setLayout(new MigLayout("fillx, insets 20", "[center]", "[center]"));

        JPanel mainPanel = new JPanel(new MigLayout("insets 50", "[][]", "[fill][grow]"));
        mainPanel.putClientProperty(FlatClientProperties.STYLE, "arc:20;background:@accentColor");
        mainPanel.setOpaque(false);

        JPanel panelForm = new JPanel(new MigLayout("wrap, insets 24", "fill, 220:260"));
        panelForm.putClientProperty(FlatClientProperties.STYLE, "arc:20;background:rgb(255,255,255)");
        panelForm.setOpaque(false);

        JLabel lbTitleForm = new JLabel("Login", JLabel.CENTER);
        lbTitleForm.putClientProperty(FlatClientProperties.STYLE, "foreground:@accentColor;font:bold +10");

        JLabel lbDescription = new JLabel("Silakan masuk untuk mengakses dashboard", JLabel.CENTER);
        lbDescription.putClientProperty(FlatClientProperties.STYLE, "foreground:@accentColor");

        JLabel lbUsername = new JLabel("Username");
        lbUsername.putClientProperty(FlatClientProperties.STYLE, "foreground:@accentColor");

        txtUsername = new JTextField();
        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan username");
        txtUsername.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                SvgIconUtil.icon("username.svg", 20, 20));
        txtUsername.putClientProperty(FlatClientProperties.STYLE, "arc:10");

        JLabel lbPassword = new JLabel("Password");
        lbPassword.putClientProperty(FlatClientProperties.STYLE, "foreground:@accentColor");

        txtPassword = new JPasswordField();
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan kata sandi");
        txtPassword.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                SvgIconUtil.icon("password.svg", 20, 20));
        txtPassword.putClientProperty(FlatClientProperties.STYLE, ""
                + "arc:10;"
                + "showRevealButton:true;"
                + "showCapsLock:true");

        btnLogin = new JButton("Login");
        btnLogin.putClientProperty(FlatClientProperties.STYLE, ""
                + "foreground:rgb(255,255,255);"
                + "background:@accentColor;"
                + "arc:10;"
                + "borderWidth:0;"
                + "focusWidth:0;"
                + "innerFocusWidth:0;"
                + "font:bold 16");
        btnLogin.addActionListener(e -> doLogin());

        panelForm.add(lbTitleForm);
        panelForm.add(lbDescription);
        panelForm.add(lbUsername, "gapy 12");
        panelForm.add(txtUsername, "hmin 34");
        panelForm.add(lbPassword, "gapy 8");
        panelForm.add(txtPassword, "hmin 34");
        panelForm.add(btnLogin, "hmin 36, gapy 18");

        JPanel panelLogo = new JPanel(new MigLayout("fill", "[center]", "[center]"));
        panelLogo.setOpaque(false);

        JLabel imageLogo = new JLabel();
        URL whiteLogoUrl = getClass().getResource(AppResources.IMAGE_BASE + "Logo_White.png");
        if (whiteLogoUrl != null) {
            imageLogo.setIcon(new AvatarIcon(whiteLogoUrl, 210, 150, 0));
        }

        JLabel lbTitleLogo = new JLabel(AppConfig.get("app.name", "Sistem Pendukung Keputusan"));
        lbTitleLogo.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(255,255,255);font:bold +14 Roboto");

        JLabel lbDetail = new JLabel(AppConfig.get("app.description", ""));
        lbDetail.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(255,255,255);font:+10 Roboto");

        JLabel lbMetode = new JLabel(AppConfig.get("app.subtitle", "Metode SMART & SAW"));
        lbMetode.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(255,255,255);font:bold +10 Roboto");

        JPanel group = new JPanel(new MigLayout("wrap", "300, center", "[]10[]5[]"));
        group.setOpaque(false);
        group.add(imageLogo);
        group.add(lbTitleLogo);
        group.add(lbDetail);
        group.add(lbMetode);

        panelLogo.add(group, "gapx 30");

        mainPanel.add(panelForm);
        mainPanel.add(panelLogo);
        add(mainPanel);
    }

    private void registerEnterKeyListeners() {
        KeyAdapter enterAdapter = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    doLogin();
                }
            }
        };
        txtUsername.addKeyListener(enterAdapter);
        txtPassword.addKeyListener(enterAdapter);
    }

    private boolean validateInput() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword()).trim();

        txtUsername.putClientProperty(FlatClientProperties.OUTLINE, null);
        txtPassword.putClientProperty(FlatClientProperties.OUTLINE, null);

        if (username.isEmpty()) {
            Toast.show(this, Toast.Type.INFO, "Silakan isi username terlebih dahulu", AlertUtils.getOptionAlert());
            txtUsername.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            txtUsername.requestFocusInWindow();
            return false;
        }
        if (password.isEmpty()) {
            Toast.show(this, Toast.Type.INFO, "Silakan isi kata sandi terlebih dahulu", AlertUtils.getOptionAlert());
            txtPassword.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            txtPassword.requestFocusInWindow();
            return false;
        }
        return true;
    }

    private void doLogin() {
        if (!validateInput()) {
            return;
        }
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        // TODO Fase 2: ganti stub preview ini dengan AuthService (BCrypt + SQLite).
        User user = authenticatePreviewUser(username, password);
        if (user != null) {
            NavigationManager.login(user);
            resetForm();
        } else {
            Toast.show(this, Toast.Type.ERROR,
                    "Username atau kata sandi salah (Mode Preview: admin/admin123 atau manajer/manajer123)",
                    AlertUtils.getOptionAlert());
        }
    }

    private User authenticatePreviewUser(String username, String password) {
        if ("admin".equals(username) && "admin123".equals(password)) {
            return new User(1L, "admin", "Staf QA Hotel (Admin)", Role.ADMIN, true);
        }
        if ("manajer".equals(username) && "manajer123".equals(password)) {
            return new User(2L, "manajer", "Duty Manager Hotel", Role.MANAJER, true);
        }
        return null;
    }

    private void resetForm() {
        txtUsername.setText("");
        txtPassword.setText("");
        txtUsername.putClientProperty(FlatClientProperties.OUTLINE, null);
        txtPassword.putClientProperty(FlatClientProperties.OUTLINE, null);
    }
}
