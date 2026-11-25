package com.grandwhiz.spk.ui.shell;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.ui.AppResources;
import com.grandwhiz.spk.ui.panel.AlternativesPanel;
import com.grandwhiz.spk.ui.panel.BackupPanel;
import com.grandwhiz.spk.ui.panel.ChangePasswordPanel;
import com.grandwhiz.spk.ui.panel.CriteriaPanel;
import com.grandwhiz.spk.ui.panel.DashboardPanel;
import com.grandwhiz.spk.ui.panel.InputScoresPanel;
import com.grandwhiz.spk.ui.panel.ReportPanel;
import com.grandwhiz.spk.ui.panel.ResultsPanel;
import com.grandwhiz.spk.ui.panel.UsersPanel;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.Color;
import java.awt.Component;
import java.net.URL;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import raven.extras.AvatarIcon;
import raven.modal.drawer.DrawerPanel;
import raven.modal.drawer.data.Item;
import raven.modal.drawer.data.MenuItem;
import raven.modal.drawer.menu.MenuAction;
import raven.modal.drawer.menu.MenuEvent;
import raven.modal.drawer.menu.MenuOption;
import raven.modal.drawer.menu.MenuStyle;
import raven.modal.drawer.renderer.DrawerStraightDotLineStyle;
import raven.modal.drawer.simple.SimpleDrawerBuilder;
import raven.modal.drawer.simple.footer.LightDarkButtonFooter;
import raven.modal.drawer.simple.footer.SimpleFooterData;
import raven.modal.drawer.simple.header.SimpleHeaderData;

/**
 * Konfigurasi Drawer Sidebar collapsible berbasis Raven Modal Dialog (persis gaya whizps-dss).
 */
public class AppDrawerBuilder extends SimpleDrawerBuilder {

    public AppDrawerBuilder() {
        super(createMenuOption());
        if (footer instanceof LightDarkButtonFooter lightDarkFooter) {
            lightDarkFooter.removeAll();
        }
        styleHeaderLabels();
    }

    private void styleHeaderLabels() {
        if (header instanceof JComponent headerComp) {
            for (Component comp : headerComp.getComponents()) {
                if (comp instanceof JPanel subPanel) {
                    int labelCount = 0;
                    for (Component subComp : subPanel.getComponents()) {
                        if (subComp instanceof JLabel label) {
                            if (labelCount == 0) {
                                label.setForeground(Color.WHITE);
                            } else if (labelCount == 1) {
                                label.setForeground(new Color(203, 213, 225));
                            }
                            labelCount++;
                        }
                    }
                }
            }
        }
    }

    @Override
    public SimpleHeaderData getSimpleHeaderData() {
        URL logoUrl = getClass().getResource(AppResources.IMAGE_BASE + "Logo_White.png");
        AvatarIcon icon = new AvatarIcon(logoUrl, 80, 50, 100f);
        icon.setType(AvatarIcon.Type.ROUND);
        icon.setBorder(0, 0);
        updateAvatarBorder(icon);

        UIManager.addPropertyChangeListener(evt -> {
            if ("lookAndFeel".equals(evt.getPropertyName())) {
                updateAvatarBorder(icon);
            }
        });

        return new SimpleHeaderData()
                .setIcon(icon)
                .setTitle(AppConfig.get("app.name", "Sistem Pendukung Keputusan"))
                .setDescription(AppConfig.get("app.subtitle", "Metode SMART & SAW"));
    }

    private void updateAvatarBorder(AvatarIcon icon) {
        Color accent = UIManager.getColor("Component.accentColor");
        if (accent == null) {
            accent = ThemePalette.ACCENT_NAVY;
        }
        icon.setBorderColor(new AvatarIcon.BorderColor(accent, 0.7f));
    }

    @Override
    public SimpleFooterData getSimpleFooterData() {
        return new SimpleFooterData().setDescription("Version v" + AppConfig.get("app.version", "1.0.0"));
    }

    public static MenuOption createMenuOption() {
        User loggedInUser = SessionContext.getCurrentUser();
        Role role = loggedInUser != null ? loggedInUser.getRole() : null;

        MenuItem[] adminMenu = new MenuItem[]{
                new Item.Label("MAIN"),
                new Item("Dashboard", "dashboard.svg", DashboardPanel.class),
                new Item.Label("MASTER"),
                new Item("Kriteria & Bobot SMART", "kriteria.svg", CriteriaPanel.class),
                new Item("Alternatif Layanan", "pelanggan.svg", AlternativesPanel.class),
                new Item.Label("PROCESS"),
                new Item("Input Skor & Periode", "input.svg", InputScoresPanel.class),
                new Item("Hasil SMART-SAW", "result.svg", ResultsPanel.class),
                new Item.Label("REPORT"),
                new Item("Laporan PDF", "pdf.svg", ReportPanel.class),
                new Item("Backup Database", "database.svg", BackupPanel.class),
                new Item.Label("OTHER"),
                new Item("Manajemen User", "user.svg", UsersPanel.class),
                new Item("Ubah Password", "password.svg", ChangePasswordPanel.class),
                new Item("About", "about.svg"),
                new Item("Logout", "logout.svg")
        };

        MenuItem[] managerMenu = new MenuItem[]{
                new Item.Label("MAIN"),
                new Item("Dashboard", "dashboard.svg", DashboardPanel.class),
                new Item.Label("PROCESS"),
                new Item("Hasil SMART-SAW", "result.svg", ResultsPanel.class),
                new Item.Label("REPORT"),
                new Item("Laporan PDF", "pdf.svg", ReportPanel.class),
                new Item.Label("OTHER"),
                new Item("Ubah Password", "password.svg", ChangePasswordPanel.class),
                new Item("About", "about.svg"),
                new Item("Logout", "logout.svg")
        };

        MenuItem[] selectedMenu;
        if (role == Role.ADMIN) {
            selectedMenu = adminMenu;
        } else if (role == Role.MANAJER) {
            selectedMenu = managerMenu;
        } else {
            selectedMenu = new MenuItem[0];
        }

        MenuOption option = new MenuOption();
        option.setMenuStyle(new MenuStyle() {
            @Override
            public void styleMenu(JComponent component) {
                component.putClientProperty(FlatClientProperties.STYLE, getDrawerBackgroundStyle());
            }

            @Override
            public void styleMenuItem(JButton menu, int[] index, boolean isMainItem) {
                menu.setForeground(Color.WHITE);
                menu.putClientProperty("Button.selectedBackground", ThemePalette.SECONDARY_NAVY);
            }
        });

        option.getMenuStyle().setDrawerLineStyleRenderer(new DrawerStraightDotLineStyle());
        option.setMenuItemAutoSelectionMode(MenuOption.MenuItemAutoSelectionMode.SELECT_SUB_MENU_LEVEL);
        option.addMenuEvent(new MenuEvent() {
            @Override
            public void selected(MenuAction action, int[] index) {
                String menuName = action.getItem().getName();
                Class<?> itemClass = action.getItem().getItemClass();

                if ("About".equalsIgnoreCase(menuName)) {
                    action.consume();
                    NavigationManager.showAbout();
                    return;
                }
                if ("Logout".equalsIgnoreCase(menuName)) {
                    action.consume();
                    NavigationManager.logout();
                    return;
                }

                if (itemClass == null || !BaseForm.class.isAssignableFrom(itemClass)) {
                    action.consume();
                    return;
                }
                @SuppressWarnings("unchecked")
                Class<? extends BaseForm> formClass = (Class<? extends BaseForm>) itemClass;
                NavigationManager.showForm(FormRegistry.getForm(formClass));
            }
        });

        option.setMenus(selectedMenu)
                .setBaseIconPath(AppResources.ICON_BASE)
                .setIconScale(0.45f);

        return option;
    }

    @Override
    public int getDrawerWidth() {
        return 270;
    }

    @Override
    public int getDrawerCompactWidth() {
        return 80;
    }

    @Override
    public int getOpenDrawerAt() {
        return 1000;
    }

    @Override
    public void build(DrawerPanel drawerPanel) {
        drawerPanel.putClientProperty(FlatClientProperties.STYLE, getDrawerBackgroundStyle());
    }

    private static String getDrawerBackgroundStyle() {
        return "background:@accentColor";
    }
}
