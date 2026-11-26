package com.grandwhiz.spk.ui.shell;

import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.auth.LoginPanel;
import com.grandwhiz.spk.ui.component.AboutPanel;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.panel.DashboardPanel;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.Color;
import java.util.List;
import javax.swing.JFrame;
import raven.modal.Drawer;
import raven.modal.ModalDialog;
import raven.modal.option.Option;

/**
 * Pengelola navigasi halaman utama, sesi login/logout, dan dialog global.
 */
public final class NavigationManager {

    private static JFrame mainFrame;
    private static MainShellPanel mainShellPanel;
    private static LoginPanel loginPanel;
    private static BaseForm currentForm;

    private NavigationManager() {
    }

    public static void install(JFrame frame) {
        mainFrame = frame;
        logout();
    }

    public static void showForm(BaseForm form) {
        if (form != currentForm) {
            currentForm = form;
            form.formCheck();
            form.formOpen();
            getMainShellPanel().setForm(form);
        }
    }

    public static void navigateTo(Class<? extends BaseForm> formClass) {
        Drawer.setSelectedItemClass(formClass);
        showForm(FormRegistry.getForm(formClass));
    }

    public static void login(User user) {
        SessionContext.setCurrentUser(user);
        if (ServiceRegistry.isInitialized()) {
            EvaluationPeriod active = ServiceRegistry.get().evaluationService().getActivePeriod()
                    .orElseGet(() -> {
                        List<EvaluationPeriod> all = ServiceRegistry.get().evaluationService().listAllPeriods();
                        return all.isEmpty() ? null : all.get(0);
                    });
            SessionContext.setActivePeriod(active);
        }
        currentForm = null;
        FormRegistry.clear();

        Drawer.installDrawer(mainFrame, new AppDrawerBuilder());
        Drawer.setVisible(true);

        MainShellPanel shell = getMainShellPanel();
        shell.refreshUserContext();
        shell.refreshPeriods();

        mainFrame.getContentPane().removeAll();
        mainFrame.getContentPane().add(shell);
        Drawer.setSelectedItemClass(DashboardPanel.class);
        mainFrame.repaint();
        mainFrame.revalidate();
    }

    public static void logout() {
        if (ServiceRegistry.isInitialized()) {
            ServiceRegistry.get().authService().logout();
        } else {
            SessionContext.clear();
        }
        currentForm = null;
        FormRegistry.clear();

        Drawer.installDrawer(mainFrame, new AppDrawerBuilder());
        Drawer.setVisible(false);

        mainFrame.getContentPane().removeAll();
        LoginPanel login = getLoginPanel();
        login.formCheck();
        login.formOpen();
        mainFrame.getContentPane().add(login);
        mainFrame.repaint();
        mainFrame.revalidate();
    }

    public static JFrame getMainFrame() {
        return mainFrame;
    }

    public static void showAbout() {
        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        ModalDialog.showModal(mainFrame, new ModalBorder(new AboutPanel(), "Tentang Aplikasi"), option);
    }

    private static MainShellPanel getMainShellPanel() {
        if (mainShellPanel == null) {
            mainShellPanel = new MainShellPanel();
        }
        return mainShellPanel;
    }

    private static LoginPanel getLoginPanel() {
        if (loginPanel == null) {
            loginPanel = new LoginPanel();
        }
        return loginPanel;
    }
}
