package com.grandwhiz.spk.ui.shell;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.ui.AppResources;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.panel.AboutPanel;
import com.grandwhiz.spk.ui.panel.CalculationPanel;
import com.grandwhiz.spk.ui.panel.ChangePasswordPanel;
import com.grandwhiz.spk.ui.panel.DashboardPanel;
import com.grandwhiz.spk.ui.panel.HistoryReportPanel;
import com.grandwhiz.spk.ui.panel.MasterUnitPanel;
import com.grandwhiz.spk.ui.panel.PeriodWeightPanel;
import com.grandwhiz.spk.ui.panel.SurveyInputPanel;
import com.grandwhiz.spk.ui.panel.UsersPanel;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Image;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import net.miginfocom.swing.MigLayout;

/**
 * Sidebar navigasi permanen (docked) di sisi kiri berwarna Navy #01305C
 * sesuai wireframe Gambar 4.11-4.16 tanpa overlay redup dan dengan penyaringan RBAC.
 */
public class SidebarPanel extends JPanel {

    private static final int WIDTH_EXPANDED = 232;
    private static final int WIDTH_COLLAPSED = 64;

    private final List<JLabel> groupLabels = new ArrayList<>();
    private final Map<Class<? extends BaseForm>, NavItem> formButtons = new LinkedHashMap<>();
    private final List<NavItem> allItems = new ArrayList<>();
    private final JLabel lbBrandTitle = new JLabel("Evaluasi Layanan");
    private final JLabel lbBrandSub = new JLabel("Hotel Grand Whiz Poins");
    private final JLabel lbFooter = new JLabel("Version v1.0.0");

    private Class<? extends BaseForm> activeClass;
    private boolean collapsed;

    public SidebarPanel() {
        setLayout(new MigLayout("wrap, fill, insets 0", "[grow]", "[pref!][grow][pref!]"));
        setBackground(ThemePalette.ACCENT_NAVY);
        setPreferredSize(new Dimension(WIDTH_EXPANDED, 0));
        setMinimumSize(new Dimension(WIDTH_COLLAPSED, 0));

        add(buildBrandHeader(), "growx");

        JPanel menuContainer = new JPanel(new MigLayout("wrap, fillx, insets 4 10 8 10", "[grow]", ""));
        menuContainer.setBackground(ThemePalette.ACCENT_NAVY);
        buildMenuEntries(menuContainer);

        JScrollPane sp = new JScrollPane(menuContainer);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getViewport().setBackground(ThemePalette.ACCENT_NAVY);
        sp.getVerticalScrollBar().putClientProperty(FlatClientProperties.STYLE, "trackArc:999;thumbArc:999;width:6");
        add(sp, "grow, push");

        JPanel footer = new JPanel(new MigLayout("fillx, insets 8 14 8 14", "[grow]", "[center]"));
        footer.setBackground(ThemePalette.ACCENT_NAVY);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 36)));
        lbFooter.setForeground(ThemePalette.BLUE_SOFT_BG);
        lbFooter.putClientProperty(FlatClientProperties.STYLE, "font:11");
        footer.add(lbFooter);
        add(footer, "growx");
    }

    private JPanel buildBrandHeader() {
        JPanel header = new JPanel(new MigLayout("fillx, insets 14 14 14 14", "[pref!]10[grow]", "[center]"));
        header.setBackground(ThemePalette.ACCENT_NAVY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(255, 255, 255, 36)));

        JLabel lbLogo = new JLabel();
        URL url = SidebarPanel.class.getResource(AppResources.IMG_LOGO_WHITE);
        if (url != null) {
            Image scaled = new ImageIcon(url).getImage().getScaledInstance(38, 38, Image.SCALE_SMOOTH);
            lbLogo.setIcon(new ImageIcon(scaled));
        }

        JPanel titles = new JPanel(new MigLayout("wrap, insets 0", "[grow]", "[]2[]"));
        titles.setOpaque(false);
        lbBrandTitle.setForeground(Color.WHITE);
        lbBrandTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");
        lbBrandSub.setForeground(ThemePalette.BLUE_SOFT_BG);
        lbBrandSub.putClientProperty(FlatClientProperties.STYLE, "font:11");
        titles.add(lbBrandTitle);
        titles.add(lbBrandSub);

        header.add(lbLogo);
        header.add(titles, "growx");
        return header;
    }

    private void buildMenuEntries(JPanel container) {
        User current = SessionContext.getCurrentUser();
        boolean isAdmin = current != null && current.role().isAdmin();

        addGroupLabel(container, "MAIN");
        addNavItem(container, "Dashboard", "dashboard.svg", DashboardPanel.class, null);

        if (isAdmin) {
            addGroupLabel(container, "MASTER");
            addNavItem(container, "Unit & Aspek Penilaian", "unit.svg", MasterUnitPanel.class, null);
            addNavItem(container, "Periode & Bobot Kriteria", "weight.svg", PeriodWeightPanel.class, null);
        }

        addGroupLabel(container, "PROCESS");
        if (isAdmin) {
            addNavItem(container, "Input & Impor Kuesioner", "input.svg", SurveyInputPanel.class, null);
        }
        addNavItem(container, "Hasil Penilaian", "ranking.svg", CalculationPanel.class, null);

        addGroupLabel(container, "REPORT");
        addNavItem(container, "Perbandingan & Laporan PDF", "report.svg", HistoryReportPanel.class, null);

        addGroupLabel(container, "OTHER");
        if (isAdmin) {
            addNavItem(container, "Manajemen User", "user.svg", UsersPanel.class, null);
        }
        addNavItem(container, "Ubah Password", "password.svg", ChangePasswordPanel.class, null);
        addNavItem(container, "About", "about.svg", AboutPanel.class, null);
        addNavItem(container, "Logout", "logout.svg", null, () -> AlertUtils.confirmDanger(
                NavigationManager.getMainFrame(),
                "Konfirmasi Logout",
                "Apakah Anda yakin ingin keluar dari sesi saat ini?",
                NavigationManager::performLogout));
    }

    private void addGroupLabel(JPanel container, String title) {
        JLabel lb = new JLabel(title);
        lb.setForeground(new Color(191, 219, 254));
        lb.putClientProperty(FlatClientProperties.STYLE, "font:bold 10");
        lb.setBorder(BorderFactory.createEmptyBorder(6, 8, 2, 4));
        groupLabels.add(lb);
        container.add(lb, "growx, hidemode 3");
    }

    private void addNavItem(
            JPanel container,
            String text,
            String iconName,
            Class<? extends BaseForm> formClass,
            Runnable customAction) {
        JButton btn = new JButton(text);
        btn.setIcon(SvgIconUtil.white(iconName, 16));
        btn.setIconTextGap(10);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(0, 32));
        btn.setFocusPainted(false);

        NavItem navItem = new NavItem(btn, text, iconName, formClass);
        allItems.add(navItem);
        if (formClass != null) {
            formButtons.put(formClass, navItem);
            btn.addActionListener(e -> NavigationManager.showForm(formClass));
        } else if (customAction != null) {
            btn.addActionListener(e -> customAction.run());
        }
        styleItemButton(navItem, false);
        container.add(btn, "growx, gapbottom 1");
    }

    public void setActiveFormClass(Class<? extends BaseForm> cls) {
        this.activeClass = cls;
        for (NavItem item : allItems) {
            boolean selected = item.formClass != null && item.formClass.equals(activeClass);
            styleItemButton(item, selected);
        }
    }

    public void toggleCollapsed() {
        collapsed = !collapsed;
        int targetW = collapsed ? WIDTH_COLLAPSED : WIDTH_EXPANDED;
        setPreferredSize(new Dimension(targetW, 0));
        lbBrandTitle.setVisible(!collapsed);
        lbBrandSub.setVisible(!collapsed);
        lbFooter.setText(collapsed ? "v1.0" : "Version v1.0.0");
        for (JLabel grp : groupLabels) {
            grp.setVisible(!collapsed);
        }
        for (NavItem item : allItems) {
            item.button.setText(collapsed ? "" : item.label);
            item.button.setToolTipText(collapsed ? item.label : null);
            item.button.setHorizontalAlignment(collapsed ? SwingConstants.CENTER : SwingConstants.LEFT);
        }
        revalidate();
        repaint();
        if (getParent() != null) {
            getParent().revalidate();
        }
    }

    private void styleItemButton(NavItem item, boolean selected) {
        JButton btn = item.button;
        if (selected) {
            btn.setBackground(ThemePalette.BLUE_INTERACTIVE);
            btn.setForeground(Color.WHITE);
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "background:#1D4ED8;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:6,10,6,10");
        } else {
            btn.setBackground(ThemePalette.ACCENT_NAVY);
            btn.setForeground(Color.WHITE);
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "background:#01305C;hoverBackground:#01274A;foreground:#FFFFFF;font:12;arc:8;borderWidth:0;margin:6,10,6,10");
        }
    }

    private record NavItem(JButton button, String label, String iconName, Class<? extends BaseForm> formClass) {
    }
}
