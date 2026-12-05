package com.grandwhiz.spk.ui.shell;

import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventListener;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

/**
 * Kelas induk seluruh panel halaman utama pada aplikasi.
 */
public class BaseForm extends JPanel {

    private LookAndFeel oldTheme = UIManager.getLookAndFeel();
    private final List<Map.Entry<EventType, EventListener>> registeredListeners = new ArrayList<>();

    public BaseForm() {
    }

    public void formInit() {
    }

    public void formOpen() {
    }

    /**
     * Melepaskan seluruh listener AppEventBus milik panel sebelum instance dibuang.
     */
    public void formDispose() {
        for (Map.Entry<EventType, EventListener> entry : registeredListeners) {
            AppEventBus.unsubscribe(entry.getKey(), entry.getValue());
        }
        registeredListeners.clear();
    }

    protected final void subscribeEvent(EventType type, EventListener listener) {
        if (type == null || listener == null) {
            return;
        }
        AppEventBus.subscribe(type, listener);
        registeredListeners.add(new AbstractMap.SimpleImmutableEntry<>(type, listener));
    }

    protected final void formCheck() {
        if (oldTheme != UIManager.getLookAndFeel()) {
            oldTheme = UIManager.getLookAndFeel();
            SwingUtilities.updateComponentTreeUI(this);
        }
    }

    /**
     * Membuat model tabel read-only standar untuk halaman berbasis BaseForm.
     */
    protected static DefaultTableModel nonEditableModel(Object[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /**
     * Menyembunyikan kolom teknis (seperti ID internal) dari tampilan JTable tanpa menghapus datanya dari model.
     */
    protected static void hideColumn(JTable table, int colIdx) {
        if (table == null || colIdx < 0 || colIdx >= table.getColumnModel().getColumnCount()) {
            return;
        }
        TableColumn tc = table.getColumnModel().getColumn(colIdx);
        tc.setMinWidth(0);
        tc.setMaxWidth(0);
        tc.setPreferredWidth(0);
        tc.setWidth(0);
    }
}
