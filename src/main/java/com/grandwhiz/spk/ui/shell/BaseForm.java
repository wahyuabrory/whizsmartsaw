package com.grandwhiz.spk.ui.shell;

import javax.swing.JPanel;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Kelas induk seluruh panel halaman utama pada aplikasi.
 */
public class BaseForm extends JPanel {

    private LookAndFeel oldTheme = UIManager.getLookAndFeel();

    public BaseForm() {
    }

    public void formInit() {
    }

    public void formOpen() {
    }

    protected final void formCheck() {
        if (oldTheme != UIManager.getLookAndFeel()) {
            oldTheme = UIManager.getLookAndFeel();
            SwingUtilities.updateComponentTreeUI(this);
        }
    }
}
