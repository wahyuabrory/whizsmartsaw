package com.grandwhiz.spk.util;

import com.grandwhiz.spk.model.User;

/**
 * Penyimpan status runtime sesi pengguna yang sedang login dan periode aktif.
 */
public final class SessionContext {

    private static User currentUser;
    private static String activePeriodLabel = "Belum ada periode (Fase 1)";

    private SessionContext() {
    }

    public static synchronized User getCurrentUser() {
        return currentUser;
    }

    public static synchronized void setCurrentUser(User user) {
        currentUser = user;
    }

    public static synchronized String getActivePeriodLabel() {
        return activePeriodLabel;
    }

    public static synchronized void setActivePeriodLabel(String label) {
        activePeriodLabel = label;
    }

    public static synchronized void clear() {
        currentUser = null;
        activePeriodLabel = "Belum ada periode (Fase 1)";
    }
}
