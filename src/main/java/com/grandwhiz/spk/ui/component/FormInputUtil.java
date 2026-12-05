package com.grandwhiz.spk.ui.component;

import java.awt.Component;
import java.awt.Container;
import java.awt.FocusTraversalPolicy;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.text.JTextComponent;

/**
 * Utilitas aksesibilitas dan perilaku navigasi fokus formulir Swing (EV-08).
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

    /**
     * Mengikat label dengan komponen input target untuk pembaca layar dan fokus aksesibel.
     */
    public static JLabel bindFieldLabel(JLabel label, Component field) {
        if (label != null && field != null) {
            label.setLabelFor(field);
        }
        return label;
    }

    /**
     * Menetapkan urutan perpindahan fokus tombol Tab secara deterministik di dalam panel atau dialog (EV-08).
     */
    public static void configureFocusOrder(Container root, Component... components) {
        if (root == null || components == null || components.length == 0) {
            return;
        }
        List<Component> order = Arrays.stream(components)
                .filter(Objects::nonNull)
                .map(c -> (c instanceof JSpinner sp && sp.getEditor() instanceof JSpinner.DefaultEditor ed)
                        ? ed.getTextField()
                        : c)
                .toList();
        if (order.isEmpty()) {
            return;
        }
        root.setFocusCycleRoot(true);
        root.setFocusTraversalPolicy(new FocusTraversalPolicy() {
            @Override
            public Component getComponentAfter(Container aContainer, Component aComponent) {
                int idx = findIndex(aComponent);
                if (idx < 0) {
                    return firstFocusable();
                }
                for (int step = 1; step <= order.size(); step++) {
                    Component candidate = order.get((idx + step) % order.size());
                    if (isEligible(candidate)) {
                        return candidate;
                    }
                }
                return order.getFirst();
            }

            @Override
            public Component getComponentBefore(Container aContainer, Component aComponent) {
                int idx = findIndex(aComponent);
                if (idx < 0) {
                    return lastFocusable();
                }
                for (int step = 1; step <= order.size(); step++) {
                    int pos = (idx - step + order.size()) % order.size();
                    Component candidate = order.get(pos);
                    if (isEligible(candidate)) {
                        return candidate;
                    }
                }
                return order.getLast();
            }

            @Override
            public Component getFirstComponent(Container aContainer) {
                return firstFocusable();
            }

            @Override
            public Component getLastComponent(Container aContainer) {
                return lastFocusable();
            }

            @Override
            public Component getDefaultComponent(Container aContainer) {
                return firstFocusable();
            }

            private int findIndex(Component comp) {
                for (int i = 0; i < order.size(); i++) {
                    Component item = order.get(i);
                    if (item == comp || (item instanceof Container c && c.isAncestorOf(comp))) {
                        return i;
                    }
                }
                return -1;
            }

            private Component firstFocusable() {
                for (Component c : order) {
                    if (isEligible(c)) return c;
                }
                return order.getFirst();
            }

            private Component lastFocusable() {
                for (int i = order.size() - 1; i >= 0; i--) {
                    if (isEligible(order.get(i))) return order.get(i);
                }
                return order.getLast();
            }

            private boolean isEligible(Component c) {
                return c.isEnabled() && c.isVisible() && c.isFocusable()
                        && (c.getParent() == null || c.getParent().isEnabled());
            }
        });
    }
}
