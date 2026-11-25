package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.miginfocom.swing.MigLayout;

/**
 * Panel empty state terpusat dengan ikon, deskripsi singkat, dan tombol aksi opsional.
 */
public class EmptyStatePanel extends JPanel {

    private final JLabel lbTitle;
    private final JLabel lbMessage;
    private final JButton btnAction;

    public EmptyStatePanel(String iconName, String title, String message, String actionText, Runnable action) {
        setLayout(new MigLayout("fill, insets 36", "[center]", "[center]"));
        putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JPanel content = new JPanel(new MigLayout("wrap, insets 10", "[center, 460!]", "[]12[]6[]14[]"));
        content.setOpaque(false);

        JLabel lbIcon = new JLabel(SvgIconUtil.icon(iconName, 48, 48));

        lbTitle = new JLabel(title, SwingConstants.CENTER);
        lbTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 16");

        lbMessage = new JLabel("<html><center>" + message + "</center></html>", SwingConstants.CENTER);
        lbMessage.setForeground(ThemePalette.TEXT_SECONDARY);
        lbMessage.putClientProperty(FlatClientProperties.STYLE, "font:13");

        content.add(lbIcon);
        content.add(lbTitle);
        content.add(lbMessage);

        if (actionText != null && !actionText.isBlank() && action != null) {
            btnAction = new JButton(actionText);
            btnAction.putClientProperty(FlatClientProperties.STYLE,
                    "background:@accentColor;foreground:rgb(255,255,255);arc:10;font:bold 13;margin:8,18,8,18");
            btnAction.addActionListener(e -> action.run());
            content.add(btnAction);
        } else {
            btnAction = null;
        }

        add(content);
    }

    public void setActionVisible(boolean visible) {
        if (btnAction != null) {
            btnAction.setVisible(visible);
        }
    }

    public void setMessageText(String title, String message) {
        lbTitle.setText(title);
        lbMessage.setText("<html><center>" + message + "</center></html>");
    }
}
