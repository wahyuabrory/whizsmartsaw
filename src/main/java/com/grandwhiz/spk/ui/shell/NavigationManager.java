package com.grandwhiz.spk.ui.shell;

import com.grandwhiz.spk.app.MainApp;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.auth.LoginPanel;
import com.grandwhiz.spk.ui.panel.DashboardPanel;
import com.grandwhiz.spk.util.AppEventBus;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import raven.modal.ModalDialog;

/**
 * Pengelola transisi navigasi antar-screen (Login <-> MainShellPanel) dengan sidebar permanen.
 */
public final class NavigationManager {

    private static MainApp mainFrame;
    private static MainShellPanel mainShell;

    private NavigationManager() {
    }

    public static void install(MainApp frame) {
        mainFrame = frame;
    }

    public static JFrame getMainFrame() {
        return mainFrame;
    }

    public static void showLogin() {
        if (mainFrame == null) {
            return;
        }
        FormRegistry.clear();
        if (mainShell != null) {
            mainShell.disposeShell();
            mainShell = null;
        }
        LoginPanel loginPanel = new LoginPanel();
        mainFrame.setContentPane(loginPanel);
        mainFrame.revalidate();
        mainFrame.repaint();
        SwingUtilities.invokeLater(loginPanel::focusUsername);
    }

    public static void showMainShell() {
        if (mainFrame == null) {
            return;
        }
        mainShell = new MainShellPanel();
        mainShell.initializeSessionView();
        mainFrame.setContentPane(mainShell);
        mainFrame.revalidate();
        mainFrame.repaint();
        showForm(DashboardPanel.class);
    }

    public static void showForm(Class<? extends BaseForm> formClass) {
        if (mainShell == null || formClass == null) {
            return;
        }
        BaseForm form = FormRegistry.getForm(formClass);
        mainShell.setContentForm(form);
    }

    public static void refreshPeriodsAndSelect(long periodId) {
        if (mainShell != null) {
            mainShell.reloadPeriodsCombo();
            mainShell.selectPeriodInCombo(periodId);
        }
    }

    public static void performLogout() {
        ModalDialog.closeAllModal();
        ServiceRegistry.getInstance().getAuthService().logout();
        AppEventBus.clearAll();
        showLogin();
    }
}
