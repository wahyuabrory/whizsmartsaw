package com.grandwhiz.spk.ui.auth;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.AppResources;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.RoundedAccentBorder;
import com.grandwhiz.spk.ui.component.RoundedStyleUtil;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import net.miginfocom.swing.MigLayout;

/**
 * Layar 1 sesuai wireframe Gambar 4.10: Split Card putih-biru terpusat.
 */
public class LoginPanel extends JPanel {

    private final JTextField txtUsername = new JTextField();
    private final JPasswordField txtPassword = new JPasswordField();
    private final JLabel lbAlertBox = new JLabel();
    private final JLabel lbCapsLock = new JLabel("Peringatan: Caps Lock aktif");
    private final JButton btnLogin = new JButton("Login");

    public LoginPanel() {
        setLayout(new MigLayout("fill, insets 24", "[center]", "[center]"));
        setBackground(ThemePalette.CANVAS);

        JPanel card = new JPanel(new MigLayout("fill, insets 0, gap 0", "[440!][420!]", "[470!]")) {
            @Override
            public void paint(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    float arc = RoundedStyleUtil.ARC_LOGIN_CARD;
                    Shape clip = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, arc, arc);
                    g2.clip(clip);
                    super.paint(g2);
                } finally {
                    g2.dispose();
                }
                Graphics2D borderG = (Graphics2D) g.create();
                try {
                    borderG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    float arc = RoundedStyleUtil.ARC_LOGIN_CARD;
                    borderG.setColor(ThemePalette.BORDER_STRONG);
                    borderG.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, arc, arc));
                } finally {
                    borderG.dispose();
                }
            }
        };
        card.setOpaque(false);
        card.setBackground(ThemePalette.SURFACE);

        card.add(buildLeftFormPanel(), "grow");
        card.add(buildRightBrandPanel(), "grow");
        add(card);

        installKeyboardHooks();
        FormInputUtil.configureFocusOrder(this, txtUsername, txtPassword, btnLogin);
    }

    private JPanel buildLeftFormPanel() {
        JPanel left = new JPanel(new MigLayout("wrap, fillx, insets 36 36 28 36", "[grow]", "[]4[]16[]12[]6[]14[]6[]4[]18[]16[]"));
        left.setBackground(ThemePalette.SURFACE);

        JLabel lbTitle = new JLabel("Login", SwingConstants.CENTER);
        lbTitle.setForeground(ThemePalette.TEXT_PRIMARY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 24");

        JLabel lbSubtitle = new JLabel("Sistem Pendukung Keputusan Evaluasi Layanan Hotel", SwingConstants.CENTER);
        lbSubtitle.setForeground(ThemePalette.TEXT_SECONDARY);
        lbSubtitle.putClientProperty(FlatClientProperties.STYLE, "font:12");

        lbAlertBox.setVisible(false);
        lbAlertBox.setOpaque(true);
        lbAlertBox.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        lbAlertBox.setForeground(ThemePalette.TEXT_PRIMARY);
        lbAlertBox.setIcon(SvgIconUtil.navy("attention.svg", 16));
        lbAlertBox.setIconTextGap(8);
        lbAlertBox.putClientProperty(FlatClientProperties.STYLE, "font:12;arc:10");
        lbAlertBox.setBorder(BorderFactory.createCompoundBorder(
                new RoundedAccentBorder(ThemePalette.ACCENT_NAVY, ThemePalette.BORDER_STRONG, 10, 4),
                BorderFactory.createEmptyBorder(7, 8, 7, 10)));

        JLabel lbUserLbl = FormInputUtil.bindFieldLabel(new JLabel("Username"), txtUsername);
        lbUserLbl.setForeground(ThemePalette.TEXT_PRIMARY);
        lbUserLbl.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");

        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan username...");
        txtUsername.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, SvgIconUtil.muted("username.svg", 16));
        txtUsername.setPreferredSize(new Dimension(0, 38));

        JLabel lbPassLbl = FormInputUtil.bindFieldLabel(new JLabel("Password"), txtPassword);
        lbPassLbl.setForeground(ThemePalette.TEXT_PRIMARY);
        lbPassLbl.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");

        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan password...");
        txtPassword.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, SvgIconUtil.muted("password.svg", 16));
        txtPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton:true");
        txtPassword.setPreferredSize(new Dimension(0, 38));

        lbCapsLock.setVisible(false);
        lbCapsLock.setForeground(ThemePalette.ACCENT_NAVY);
        lbCapsLock.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");

        btnLogin.setPreferredSize(new Dimension(0, 40));
        btnLogin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLogin.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 13;arc:10;borderWidth:0");
        btnLogin.addActionListener(e -> performLogin());

        JLabel lbHint = new JLabel("Menu otomatis menyesuaikan peran Admin atau Manajer.", SwingConstants.CENTER);
        lbHint.setForeground(ThemePalette.TEXT_SECONDARY);
        lbHint.putClientProperty(FlatClientProperties.STYLE, "font:11");
        lbHint.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)));

        left.add(lbTitle, "growx");
        left.add(lbSubtitle, "growx");
        left.add(lbAlertBox, "growx, hidemode 3");
        left.add(lbUserLbl, "growx");
        left.add(txtUsername, "growx");
        left.add(lbPassLbl, "growx");
        left.add(txtPassword, "growx");
        left.add(lbCapsLock, "growx, hidemode 3");
        left.add(btnLogin, "growx");
        left.add(lbHint, "growx, pushy, aligny bottom");
        return left;
    }

    private JPanel buildRightBrandPanel() {
        JPanel right = new JPanel(new MigLayout("wrap, fill, insets 32", "[grow, center]", "[push]18[]6[]14[]14[][push]"));
        right.setBackground(ThemePalette.ACCENT_NAVY);

        JLabel lbLogo = new JLabel();
        URL logoUrl = LoginPanel.class.getResource(AppResources.IMG_LOGO_WHITE);
        if (logoUrl != null) {
            ImageIcon raw = new ImageIcon(logoUrl);
            Image scaled = raw.getImage().getScaledInstance(170, -1, Image.SCALE_SMOOTH);
            lbLogo.setIcon(new ImageIcon(scaled));
        }

        JLabel lbHeadline = new JLabel("SPK Evaluasi Layanan", SwingConstants.CENTER);
        lbHeadline.setForeground(Color.WHITE);
        lbHeadline.putClientProperty(FlatClientProperties.STYLE, "font:bold 20");

        JLabel lbHotel = new JLabel("Hotel Grand Whiz Poins Simatupang", SwingConstants.CENTER);
        lbHotel.setForeground(ThemePalette.BLUE_SOFT_BG);
        lbHotel.putClientProperty(FlatClientProperties.STYLE, "font:14");

        JPanel divider = new JPanel();
        divider.setPreferredSize(new Dimension(120, 2));
        divider.setBackground(ThemePalette.BLUE_SOFT_BG);
        divider.putClientProperty(FlatClientProperties.STYLE, "arc:999;background:#DBEAFE");

        JLabel lbMethod = new JLabel("Sistem Pendukung Keputusan Kepuasan Tamu", SwingConstants.CENTER);
        lbMethod.setForeground(Color.WHITE);
        lbMethod.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        right.add(lbLogo);
        right.add(lbHeadline, "growx");
        right.add(lbHotel, "growx");
        right.add(divider, "w 120!, h 2!");
        right.add(lbMethod, "growx");
        return right;
    }

    private void installKeyboardHooks() {
        txtUsername.addActionListener(e -> txtPassword.requestFocusInWindow());
        txtPassword.addActionListener(e -> performLogin());
        txtPassword.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                updateCapsLockState();
            }
        });
    }

    private void updateCapsLockState() {
        try {
            boolean caps = Toolkit.getDefaultToolkit().getLockingKeyState(KeyEvent.VK_CAPS_LOCK);
            lbCapsLock.setVisible(caps);
        } catch (UnsupportedOperationException ignored) {
            lbCapsLock.setVisible(false);
        }
    }

    public void focusUsername() {
        txtUsername.requestFocusInWindow();
    }

    private void performLogin() {
        lbAlertBox.setVisible(false);
        btnLogin.setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        String user = txtUsername.getText();
        String pass = new String(txtPassword.getPassword());

        new SwingWorker<Void, Void>() {
            private Exception error;

            @Override
            protected Void doInBackground() {
                try {
                    ServiceRegistry.getInstance().getAuthService().login(user, pass);
                } catch (Exception ex) {
                    error = ex;
                }
                return null;
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                btnLogin.setEnabled(true);
                if (error == null) {
                    NavigationManager.showMainShell();
                } else {
                    String msg = (error instanceof ValidationException)
                            ? error.getMessage()
                            : "Terjadi gangguan autentikasi: " + error.getMessage();
                    lbAlertBox.setText(msg);
                    lbAlertBox.setVisible(true);
                    txtPassword.selectAll();
                    txtPassword.requestFocusInWindow();
                }
            }
        }.execute();
    }
}
