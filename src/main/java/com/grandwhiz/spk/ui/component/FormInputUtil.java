package com.grandwhiz.spk.ui.component;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.text.JTextComponent;

/**
 * Utilitas perilaku input formulir Swing.
 */
public final class FormInputUtil {

    private FormInputUtil() {
    }

    /**
     * Mengikat tombol Enter pada komponen input teks satu baris untuk memicu aksi simpan/kirim.
     */
    public static void bindEnterKey(Runnable action, JTextComponent... fields) {
        if (action == null || fields == null || fields.length == 0) {
            return;
        }
        KeyAdapter enterAdapter = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    action.run();
                }
            }
        };
        for (JTextComponent field : fields) {
            if (field != null) {
                field.addKeyListener(enterAdapter);
            }
        }
    }
}
