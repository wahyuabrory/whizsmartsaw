package com.grandwhiz.spk.util;

import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.User;

/**
 * Penyimpan status runtime sesi pengguna yang sedang login dan periode aktif.
 */
public final class SessionContext {

    private static User currentUser;
    private static EvaluationPeriod activePeriod;
    private static String activePeriodLabel = "Belum ada periode (Fase 1)";

    private SessionContext() {
    }

    public static synchronized User getCurrentUser() {
        return currentUser;
    }

    public static synchronized void setCurrentUser(User user) {
        currentUser = user;
    }

    public static synchronized EvaluationPeriod getActivePeriod() {
        return activePeriod;
    }

    public static synchronized void setActivePeriod(EvaluationPeriod period) {
        activePeriod = period;
        if (period != null) {
            activePeriodLabel = period.getDisplayLabel();
        }
    }

    public static synchronized String getActivePeriodLabel() {
        return activePeriod != null ? activePeriod.getDisplayLabel() : activePeriodLabel;
    }

    public static synchronized void setActivePeriodLabel(String label) {
        activePeriodLabel = label;
    }

    public static synchronized void clear() {
        currentUser = null;
        activePeriod = null;
        activePeriodLabel = "Belum ada periode (Fase 1)";
    }
}
