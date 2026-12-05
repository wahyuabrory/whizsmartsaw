package com.grandwhiz.spk.ui.shell;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;

/**
 * Shell utama pasca-login: sidebar permanen #01305C tanpa footer versi,
 * topbar bersih tanpa selektor periode, dan area konten utama #F4F6F9 tanpa footer bawah.
 */
public class MainShellPanel extends JPanel {

    private final SidebarPanel sidebarPanel = new SidebarPanel();
    private final JLabel lbUserBadge = new JLabel();
    private final JPanel bodyContainer = new JPanel(new BorderLayout());

    private BaseForm activeForm;

    public MainShellPanel() {
        setLayout(new BorderLayout());
        setBackground(ThemePalette.CANVAS);

        add(sidebarPanel, BorderLayout.WEST);

        JPanel rightArea = new JPanel(new BorderLayout());
        rightArea.setMinimumSize(new Dimension(0, 0));
        rightArea.setBackground(ThemePalette.CANVAS);
        rightArea.add(createTopToolbar(), BorderLayout.NORTH);
        bodyContainer.setBackground(ThemePalette.CANVAS);
        bodyContainer.setMinimumSize(new Dimension(0, 0));
        rightArea.add(bodyContainer, BorderLayout.CENTER);
        add(rightArea, BorderLayout.CENTER);

        AppEventBus.subscribe(EventType.USERS_UPDATED, e -> updateUserBadge());
    }

    private JPanel createTopToolbar() {
        JPanel top = new JPanel(new MigLayout("fillx, insets 8 14 8 16", "[pref!][0, grow][pref!]", "[center]"));
        top.setMinimumSize(new Dimension(0, 0));
        top.setBackground(ThemePalette.SURFACE);
        top.setPreferredSize(new Dimension(0, 50));
        top.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemePalette.BORDER));

        JButton btnToggle = new JButton(SvgIconUtil.navy("menu.svg", 18));
        btnToggle.setToolTipText("Ciutkan / Lebarkan Menu Samping");
        btnToggle.putClientProperty(FlatClientProperties.STYLE,
                "arc:8;background:#F8FAFC;borderColor:#CBD5E1;borderWidth:1;margin:6,8,6,8");
        btnToggle.addActionListener(e -> sidebarPanel.toggleCollapsed());

        lbUserBadge.setIcon(SvgIconUtil.navy("user_profile.svg", 15));
        lbUserBadge.setIconTextGap(8);
        lbUserBadge.setForeground(ThemePalette.ACCENT_NAVY);
        lbUserBadge.setOpaque(true);
        lbUserBadge.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        lbUserBadge.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        lbUserBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)));

        top.add(btnToggle);
        top.add(new JLabel(), "wmin 0, growx");
        top.add(lbUserBadge, "wmin 0, align right");
        return top;
    }

    public void initializeSessionView() {
        updateUserBadge();
        syncDefaultActivePeriod();
    }

    public void setContentForm(BaseForm form) {
        if (form != null) {
            sidebarPanel.setActiveFormClass(form.getClass());
        }
        if (activeForm == form && form != null) {
            form.formOpen();
            return;
        }
        activeForm = form;
        bodyContainer.removeAll();
        if (form != null) {
            bodyContainer.add(form, BorderLayout.CENTER);
            form.formOpen();
        }
        bodyContainer.revalidate();
        bodyContainer.repaint();
    }

    public void syncDefaultActivePeriod() {
        List<EvaluationPeriod> periods = ServiceRegistry.getInstance().getEvaluationService().listAllPeriods();
        EvaluationPeriod current = SessionContext.getActivePeriod();
        EvaluationPeriod match = null;
        for (EvaluationPeriod p : periods) {
            if (current != null && p.id() == current.id()) {
                match = p;
                break;
            }
        }
        if (match == null && !periods.isEmpty()) {
            match = periods.getFirst();
        }
        SessionContext.setActivePeriod(match);
    }

    public void selectActivePeriod(long periodId) {
        ServiceRegistry.getInstance().getEvaluationService().findPeriodById(periodId)
                .ifPresent(SessionContext::setActivePeriod);
        AppEventBus.publish(EventType.PERIOD_CHANGED);
        if (activeForm != null) {
            activeForm.formOpen();
        }
    }

    public void updateUserBadge() {
        User user = SessionContext.getCurrentUser();
        if (user == null) {
            lbUserBadge.setText("-");
        } else {
            lbUserBadge.setText(user.fullName() + " | " + user.getRoleLabel());
        }
    }

    public void disposeShell() {
        if (activeForm != null) {
            activeForm.formDispose();
        }
    }
}
