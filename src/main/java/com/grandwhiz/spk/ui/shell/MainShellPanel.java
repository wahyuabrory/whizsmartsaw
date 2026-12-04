package com.grandwhiz.spk.ui.shell;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.miginfocom.swing.MigLayout;

/**
 * Shell utama pasca-login sesuai wireframe Gambar 4.11-4.16:
 * sidebar permanen #01305C di sisi kiri (dapat diciutkan via tombol menu),
 * top toolbar bebas tabrakan kontrol jendela, konten utama #F4F6F9, serta footer status & jam.
 */
public class MainShellPanel extends JPanel {

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss 'WIB'");

    private final SidebarPanel sidebarPanel = new SidebarPanel();
    private final JComboBox<EvaluationPeriod> periodCombo = new JComboBox<>();
    private final JLabel lbUserBadge = new JLabel();
    private final JPanel bodyContainer = new JPanel(new BorderLayout());
    private final JLabel lbDbStatus = new JLabel();
    private final JLabel lbClock = new JLabel();
    private final Timer clockTimer;

    private BaseForm activeForm;
    private boolean updatingPeriodCombo;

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
        rightArea.add(createFooterBar(), BorderLayout.SOUTH);
        add(rightArea, BorderLayout.CENTER);

        AppEventBus.subscribe(EventType.PERIOD_CHANGED, e -> reloadPeriodsCombo());
        AppEventBus.subscribe(EventType.USERS_UPDATED, e -> updateUserBadge());

        clockTimer = new Timer(1000, e -> updateClock());
        clockTimer.start();
    }

    private JPanel createTopToolbar() {
        JPanel top = new JPanel(new MigLayout("fillx, insets 8 14 8 16", "[pref!]10[pref!]6[0, 180:280:380, grow][pref!]", "[center]"));
        top.setMinimumSize(new Dimension(0, 0));
        top.setBackground(ThemePalette.SURFACE);
        top.setPreferredSize(new Dimension(0, 52));
        top.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemePalette.BORDER));

        JButton btnToggle = new JButton(SvgIconUtil.navy("menu.svg", 18));
        btnToggle.setToolTipText("Ciutkan / Lebarkan Menu Samping");
        btnToggle.putClientProperty(FlatClientProperties.STYLE,
                "arc:8;background:#F8FAFC;borderColor:#CBD5E1;borderWidth:1;margin:6,8,6,8");
        btnToggle.addActionListener(e -> sidebarPanel.toggleCollapsed());

        JLabel lbPeriod = new JLabel("Periode:");
        lbPeriod.setForeground(ThemePalette.TEXT_SECONDARY);
        lbPeriod.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        periodCombo.setMinimumSize(new Dimension(0, 34));
        periodCombo.setPreferredSize(new Dimension(300, 34));
        periodCombo.putClientProperty(FlatClientProperties.STYLE, "arc:8;font:13");
        periodCombo.addActionListener(e -> {
            if (updatingPeriodCombo) {
                return;
            }
            Object selected = periodCombo.getSelectedItem();
            if (selected instanceof EvaluationPeriod period) {
                SessionContext.setActivePeriod(period);
                if (activeForm != null) {
                    activeForm.formOpen();
                }
            }
        });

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
        top.add(lbPeriod);
        top.add(periodCombo, "wmin 0, growx");
        top.add(lbUserBadge, "wmin 0, align right");
        return top;
    }

    private JPanel createFooterBar() {
        JPanel footer = new JPanel(new MigLayout("fillx, insets 6 16 6 16", "[pref!][0, grow, center][pref!, right]", "[center]"));
        footer.setMinimumSize(new Dimension(0, 0));
        footer.setBackground(ThemePalette.SURFACE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER));

        AppConfig cfg = ServiceRegistry.getInstance().getAppConfig();
        JLabel lbApp = new JLabel("SPK Evaluasi Layanan Hotel v" + cfg.getAppVersion());
        lbApp.setForeground(ThemePalette.TEXT_SECONDARY);
        lbApp.putClientProperty(FlatClientProperties.STYLE, "font:11");

        lbDbStatus.setIcon(SvgIconUtil.muted("database.svg", 13));
        lbDbStatus.setIconTextGap(6);
        lbDbStatus.setForeground(ThemePalette.TEXT_SECONDARY);
        lbDbStatus.putClientProperty(FlatClientProperties.STYLE, "font:11");
        lbDbStatus.setText(ServiceRegistry.getInstance().getDatabaseConfig().getConnectionSummary());

        lbClock.setForeground(ThemePalette.TEXT_SECONDARY);
        lbClock.putClientProperty(FlatClientProperties.STYLE, "font:11");
        updateClock();

        footer.add(lbApp, "wmin 0");
        footer.add(lbDbStatus, "wmin 0");
        footer.add(lbClock, "wmin 0");
        return footer;
    }

    public void initializeSessionView() {
        updateUserBadge();
        reloadPeriodsCombo();
        updateDbStatus();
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

    public void reloadPeriodsCombo() {
        updatingPeriodCombo = true;
        try {
            List<EvaluationPeriod> periods = ServiceRegistry.getInstance().getEvaluationService().listAllPeriods();
            EvaluationPeriod current = SessionContext.getActivePeriod();
            periodCombo.removeAllItems();
            EvaluationPeriod match = null;
            for (EvaluationPeriod p : periods) {
                periodCombo.addItem(p);
                if (current != null && p.id() == current.id()) {
                    match = p;
                }
            }
            if (match == null && !periods.isEmpty()) {
                match = periods.getFirst();
            }
            if (match != null) {
                periodCombo.setSelectedItem(match);
                SessionContext.setActivePeriod(match);
            }
        } finally {
            updatingPeriodCombo = false;
        }
    }

    public void selectPeriodInCombo(long periodId) {
        updatingPeriodCombo = true;
        try {
            for (int i = 0; i < periodCombo.getItemCount(); i++) {
                EvaluationPeriod item = periodCombo.getItemAt(i);
                if (item.id() == periodId) {
                    periodCombo.setSelectedIndex(i);
                    SessionContext.setActivePeriod(item);
                    break;
                }
            }
        } finally {
            updatingPeriodCombo = false;
        }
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

    private void updateDbStatus() {
        boolean ok = ServiceRegistry.getInstance().getDatabaseConfig().testConnection();
        String summary = ServiceRegistry.getInstance().getDatabaseConfig().getConnectionSummary();
        lbDbStatus.setText((ok ? "Terhubung " : "Terputus ") + summary);
    }

    private void updateClock() {
        lbClock.setText(LocalDateTime.now().format(CLOCK_FMT));
    }

    public void disposeShell() {
        clockTimer.stop();
        if (activeForm != null) {
            activeForm.formDispose();
        }
    }
}
