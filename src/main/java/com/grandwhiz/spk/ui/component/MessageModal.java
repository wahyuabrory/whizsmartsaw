package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.grandwhiz.spk.ui.AppResources;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.text.DefaultCaret;
import net.miginfocom.swing.MigLayout;
import raven.modal.Toast;
import raven.modal.listener.ModalCallback;
import raven.modal.toast.ToastPanel;

/**
 * Dialog pesan konfirmasi & notifikasi berbasis ModalBorder bergaya whizps-dss.
 */
public class MessageModal extends ModalBorder {

    private final Type type;

    public MessageModal(Type type, String message, String title, int optionType, ModalCallback callback) {
        super(createMessage(type, message), title, optionType, callback);
        this.type = type;
    }

    private static Component createMessage(Type type, String message) {
        JTextArea text = new JTextArea(message);
        text.setWrapStyleWord(true);
        text.setLineWrap(true);
        text.setEditable(false);
        text.setCaret(new DefaultCaret() {
            @Override
            public void paint(Graphics g) {
            }
        });
        String gap = type == Type.DEFAULT ? "30" : "62";
        text.putClientProperty(FlatClientProperties.STYLE, "" +
                "border:0," + gap + ",10,30;" +
                "[light]foreground:lighten($Label.foreground,20%);" +
                "[dark]foreground:darken($Label.foreground,20%);");
        return text;
    }

    @Override
    protected JComponent createTitleComponent(String title) {
        if (type == Type.DEFAULT) {
            return super.createTitleComponent(title);
        }
        Icon icon = createIcon(type);
        JLabel label = (JLabel) super.createTitleComponent(title);
        label.setIconTextGap(10);
        label.setIcon(icon);
        return label;
    }

    @Override
    protected JComponent createOptionButton(Option[] optionsType) {
        JPanel panel = (JPanel) super.createOptionButton(optionsType);
        if (panel == null) {
            return null;
        }
        if (panel.getLayout() instanceof MigLayout layout) {
            layout.setColumnConstraints("[]12[]");
        }

        Component[] components = panel.getComponents();
        panel.removeAll();
        for (int i = components.length - 1; i >= 0; i--) {
            panel.add(components[i]);
        }
        return panel;
    }

    @Override
    protected JButton createButtonOption(Option option) {
        JButton button = super.createButtonOption(option);
        if (button.isDefaultButton()) {
            button.setIcon(SvgIconUtil.white("check.svg", 14));
            button.putClientProperty(FlatClientProperties.STYLE, "" +
                    "arc:10;" +
                    "margin:4,16,4,16;" +
                    "borderWidth:0;" +
                    "focusWidth:2;" +
                    "background:@accentColor;" +
                    "foreground:#FFFFFF;");
        } else {
            button.setIcon(SvgIconUtil.navy("cancel.svg", 14));
            button.putClientProperty(FlatClientProperties.STYLE, "" +
                    "arc:10;" +
                    "margin:4,16,4,16;" +
                    "borderWidth:1;" +
                    "focusWidth:2;" +
                    "background:#FFFFFF;" +
                    "borderColor:@accentColor;" +
                    "focusedBorderColor:#1D4ED8;" +
                    "hoverBorderColor:@accentColor;" +
                    "foreground:@accentColor;");
        }
        return button;
    }

    protected Icon createIcon(Type type) {
        String iconName = switch (type) {
            case SUCCESS -> "ok.svg";
            case WARNING, ERROR -> "attention.svg";
            default -> "about.svg";
        };
        return SvgIconUtil.navy(iconName, 24);
    }

    protected String[] getColorKey(Type type) {
        return new String[]{"$Component.accentColor", "$Component.accentColor"};
    }

    private Toast.Type asToastType(Type type) {
        return switch (type) {
            case DEFAULT -> Toast.Type.DEFAULT;
            case SUCCESS -> Toast.Type.SUCCESS;
            case INFO -> Toast.Type.INFO;
            case WARNING -> Toast.Type.WARNING;
            case ERROR -> Toast.Type.ERROR;
        };
    }

    public enum Type {
        DEFAULT, SUCCESS, INFO, WARNING, ERROR
    }
}
