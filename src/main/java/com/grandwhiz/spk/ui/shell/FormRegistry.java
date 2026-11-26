package com.grandwhiz.spk.ui.shell;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;
import javax.swing.SwingUtilities;

/**
 * Registry singleton penyimpan instance BaseForm per kelas agar navigasi instan.
 */
public final class FormRegistry {

    private static final Map<Class<? extends BaseForm>, BaseForm> FORMS_MAP = new HashMap<>();

    private FormRegistry() {
    }

    public static synchronized BaseForm getForm(Class<? extends BaseForm> cls) {
        BaseForm existing = FORMS_MAP.get(cls);
        if (existing != null) {
            return existing;
        }
        try {
            BaseForm form = cls.getDeclaredConstructor().newInstance();
            FORMS_MAP.put(cls, form);
            SwingUtilities.invokeLater(form::formInit);
            return form;
        } catch (NoSuchMethodException | InvocationTargetException
                 | InstantiationException | IllegalAccessException ex) {
            throw new IllegalStateException("Gagal membuat form " + cls.getName(), ex);
        }
    }

    public static synchronized void clear() {
        for (BaseForm form : FORMS_MAP.values()) {
            form.formDispose();
        }
        FORMS_MAP.clear();
    }
}
