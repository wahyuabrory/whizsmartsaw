package com.grandwhiz.spk.ui.shell;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.BorderLayout;
import java.awt.Component;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JToolBar;
import javax.swing.Timer;
import net.miginfocom.swing.MigLayout;
import raven.modal.Drawer;

/**
 * Kerangka utama jendela pasca-login (Header, Main Content, & Status Footer) bergaya whizps-dss.
 */
public class MainShellPanel extends JPanel {

    private static final SimpleDateFormat CLOCK_FORMAT = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");

    private JPanel mainPanel;
    private JComboBox<EvaluationPeriod> cbxActivePeriod;
    private JLabel lbUserBadge;
    private boolean suppressPeriodEvents = false;

    public MainShellPanel() {
        init();
        AppEventBus.subscribe(EventType.PERIOD_CHANGED, event -> refreshPeriods());
        AppEventBus.subscribe(EventType.CALCULATION_UPDATED, event -> refreshPeriods());
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap, insets 0, gap 0", "[fill]", "[][fill, grow][][]"));
        add(createHeader());
        add(createMain());
        add(new JSeparator(), "height 2!");
        add(createFooter());
        refreshUserContext();
    }

    private JPanel createHeader() {
        JPanel panel = new JPanel(new MigLayout("insets 4 12 4 18", "[]push[][]", "36!"));

        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        JButton buttonDrawer = new JButton(SvgIconUtil.icon("menu.svg", 0.85f));
        buttonDrawer.setToolTipText("Buka / Kecilkan Menu");
        buttonDrawer.addActionListener(e -> {
            if (Drawer.isOpen()) {
                Drawer.showDrawer();
            } else {
                Drawer.toggleMenuOpenMode();
            }
        });
        toolbar.add(buttonDrawer);

        JPanel periodPanel = new JPanel(new MigLayout("insets 0, gapx 6", "[][240!]", "[]"));
        periodPanel.setOpaque(false);
        JLabel lbPeriod = new JLabel("Periode:");
        lbPeriod.putClientProperty(FlatClientProperties.STYLE, "font:bold 12;foreground:@secondaryColor");
        cbxActivePeriod = new JComboBox<>();
        cbxActivePeriod.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof EvaluationPeriod period) {
                    setText(period.getDisplayLabel() + (period.isActive() ? " (Aktif)" : ""));
                } else {
                    setText("Belum ada periode evaluasi");
                }
                return this;
            }
        });
        cbxActivePeriod.addActionListener(e -> {
            if (suppressPeriodEvents) {
                return;
            }
            Object selected = cbxActivePeriod.getSelectedItem();
            if (selected instanceof EvaluationPeriod period) {
                EvaluationPeriod current = SessionContext.getActivePeriod();
                if (current == null || current.getId() != period.getId()) {
                    SessionContext.setActivePeriod(period);
                    AppEventBus.publish(EventType.PERIOD_CHANGED);
                }
            }
        });
        periodPanel.add(lbPeriod);
        periodPanel.add(cbxActivePeriod, "h 30!");

        lbUserBadge = new JLabel();
        lbUserBadge.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");

        panel.add(toolbar);
        panel.add(periodPanel, "gapx 12");
        panel.add(lbUserBadge);
        return panel;
    }

    private JPanel createMain() {
        mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(ThemePalette.CANVAS);
        return mainPanel;
    }

    private JPanel createFooter() {
        JPanel panel = new JPanel(new MigLayout("insets 2 14 2 14, al trailing center, gapx 10, height 30!", "[]push[][][]", "fill"));

        JLabel lbAppVersion = new JLabel(
                AppConfig.get("app.name", "Sistem Pendukung Keputusan")
                        + " — " + AppConfig.get("app.subtitle", "Metode SMART & SAW")
                        + " v" + AppConfig.get("app.version", "1.0.0"));
        lbAppVersion.putClientProperty(FlatClientProperties.STYLE, "foreground:$Label.disabledForeground");
        lbAppVersion.setIcon(SvgIconUtil.uiColoredIcon("app.svg", 0.65f, "Label.disabledForeground"));

        String javaVendor = System.getProperty("java.vendor", "");
        if ("Oracle Corporation".equals(javaVendor)) {
            javaVendor = "";
        }
        String javaLabel = String.format("Running on: Java %s v%s", javaVendor, System.getProperty("java.version", "").trim());
        JLabel lbJava = new JLabel(javaLabel);
        lbJava.putClientProperty(FlatClientProperties.STYLE, "foreground:$Label.disabledForeground");
        lbJava.setIcon(SvgIconUtil.uiColoredIcon("java.svg", 0.65f, "Label.disabledForeground"));

        JLabel lbDate = new JLabel(CLOCK_FORMAT.format(new Date()));
        lbDate.putClientProperty(FlatClientProperties.STYLE, "foreground:$Label.disabledForeground");
        Timer timer = new Timer(1000, e -> lbDate.setText(CLOCK_FORMAT.format(new Date())));
        timer.start();

        panel.add(lbAppVersion);
        panel.add(lbJava);
        panel.add(new JSeparator(JSeparator.VERTICAL));
        panel.add(lbDate);
        return panel;
    }

    public final void refreshUserContext() {
        User user = SessionContext.getCurrentUser();
        if (user == null) {
            lbUserBadge.setText("");
            return;
        }
        String roleCode = user.getRole() != null ? user.getRole().getCode() : Role.MANAJER.getCode();
        lbUserBadge.setText(user.getFullName() + " [" + roleCode + "]");
        lbUserBadge.setForeground(user.getRole() == Role.ADMIN ? ThemePalette.ACCENT_NAVY : ThemePalette.RANK_GOOD_FG);
    }

    public final void refreshPeriods() {
        if (!ServiceRegistry.isInitialized()) {
            return;
        }
        suppressPeriodEvents = true;
        try {
            List<EvaluationPeriod> periods = ServiceRegistry.get().evaluationService().listAllPeriods();
            cbxActivePeriod.removeAllItems();
            if (periods.isEmpty()) {
                cbxActivePeriod.addItem(null);
                SessionContext.setActivePeriod(null);
                return;
            }
            for (EvaluationPeriod period : periods) {
                cbxActivePeriod.addItem(period);
            }

            EvaluationPeriod target = SessionContext.getActivePeriod();
            int selectedIdx = -1;
            if (target != null) {
                for (int i = 0; i < periods.size(); i++) {
                    if (periods.get(i).getId() == target.getId()) {
                        selectedIdx = i;
                        break;
                    }
                }
            }
            if (selectedIdx < 0) {
                for (int i = 0; i < periods.size(); i++) {
                    if (periods.get(i).isActive()) {
                        selectedIdx = i;
                        break;
                    }
                }
            }
            if (selectedIdx < 0) {
                selectedIdx = 0;
            }
            cbxActivePeriod.setSelectedIndex(selectedIdx);
            SessionContext.setActivePeriod(periods.get(selectedIdx));
        } finally {
            suppressPeriodEvents = false;
        }
    }

    public void setForm(BaseForm form) {
        mainPanel.removeAll();
        mainPanel.add(form, BorderLayout.CENTER);
        mainPanel.repaint();
        mainPanel.revalidate();
    }
}
