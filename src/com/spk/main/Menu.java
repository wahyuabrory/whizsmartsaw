package com.spk.main;

import com.spk.form.FormDashboard;
import com.spk.form.FormUser;
import com.spk.form.input.FormChangePassword;
import com.spk.form.input.FormUserProfile;
import com.spk.model.User;
import com.spk.utils.AppConfig;
import com.spk.utils.AppResources;
import com.formdev.flatlaf.FlatClientProperties;
import com.spk.form.FormAlternatif;
import com.spk.form.FormHasilSAW;
import com.spk.form.FormHasilSMART;
import com.spk.form.FormKriteria;
import com.spk.form.FormPerhitunganSAW;
import com.spk.form.FormPerhitunganSMART;
import com.spk.form.FormSubKriteria;
import com.spk.form.ReportAlternatif;
import com.spk.form.ReportHasilSAW;
import com.spk.form.ReportHasilSMART;
import com.spk.form.ReportKriteria;
import com.spk.form.ReportNilaiAlternatif;
import com.spk.form.ReportRanking;
import com.spk.form.ReportSubKriteria;
import com.spk.form.input.FormInputNilai;

import java.awt.Color;
import java.awt.Component;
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
 *
 * @author Kidou Code
 */
public class Menu extends SimpleDrawerBuilder{

    public Menu() {
        super(createSimpleMenuOption());
        LightDarkButtonFooter lightDarkButtonFooter = (LightDarkButtonFooter) footer;
        lightDarkButtonFooter.removeAll();
        setColorTitle();
    }

    private void setColorTitle(){
        if(header instanceof JComponent){
            for(Component comp : ((JComponent) header).getComponents()){
                if(comp instanceof JPanel){
                    int labelCount = 0;
                    
                    for(Component subComp : ((JPanel) comp).getComponents()){
                        if(subComp instanceof JLabel){
                            if(labelCount == 0 ){
                                ((JLabel) subComp).setForeground(Color.WHITE);
                            }else if(labelCount == 1){
                                ((JLabel) subComp).setForeground(Color.GRAY);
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
        AvatarIcon icon;
        icon = new AvatarIcon(getClass().getResource("/com/spk/assets/Logo_White.png"), 80, 50, 100f);
        icon.setType(AvatarIcon.Type.ROUND);
        icon.setBorder(0, 0);
        
        changeAvatarIconBorderColor(icon);
        
        UIManager.addPropertyChangeListener((evt) -> {
            if(evt.getPropertyName().equals("lookAndFeel")){
                changeAvatarIconBorderColor(icon);
            }
        });
        
        return new SimpleHeaderData()
                .setIcon(icon)
                .setTitle(AppConfig.get("app.name"))
                .setDescription(AppConfig.get("app.metode"));
    }

    private void changeAvatarIconBorderColor(AvatarIcon icon){
        icon.setBorderColor(new AvatarIcon.BorderColor(UIManager.getColor("Component.accentColor"),0.7f));
    }
    
    @Override
    public SimpleFooterData getSimpleFooterData() {
        return new SimpleFooterData().setDescription("Version " + AppConfig.get("app.version"));
    }
    
    public static MenuOption createSimpleMenuOption() {
        User loggedInUser = FormManager.getLoggedInUser();
        String role = loggedInUser != null ? loggedInUser.getRole() : "Guest";

        MenuOption simpleMenuOption = new MenuOption();

        // === Menu Admin ===
        MenuItem[] adminMenu = new MenuItem[]{
            new Item.Label("MAIN"),
            new Item("Dashboard", "dashboard.svg", FormDashboard.class),
            new Item.Label("MASTER"),
            new Item("Kriteria", "kriteria.svg",FormKriteria.class),
            new Item("Sub Kriteria", "sub_kriteria.svg",FormSubKriteria.class),
            new Item("Alternatif", "pelanggan.svg",FormAlternatif.class),
            new Item.Label("PROCESS"),
            new Item("Input Nilai", "input.svg",FormInputNilai.class),
            new Item("Perhitungan SAW", "spk.svg",FormPerhitunganSAW.class),
            new Item("Perhitungan SMART", "spk.svg",FormPerhitunganSMART.class),
            new Item("Hasil Perhitungan SAW", "result.svg",FormHasilSAW.class),
            new Item("Hasil Perhitungan SMART", "result.svg",FormHasilSMART.class),
            new Item.Label("REPORT"),
            new Item("Report", "report.svg")
                .subMenu("Report Kriteria",ReportKriteria.class)
                .subMenu("Report Sub Kriteria",ReportSubKriteria.class)
                .subMenu("Report Alternatif",ReportAlternatif.class)
                .subMenu("Report Nilai Alternatif",ReportNilaiAlternatif.class)
                .subMenu("Report Hasil Perhitungan SAW",ReportHasilSAW.class)
                .subMenu("Report Hasil Perhitungan SMART",ReportHasilSMART.class)
                .subMenu("Report Hasil Ranking",ReportRanking.class),
            new Item.Label("OTHER"),
            new Item("Management User", "user.svg")
                .subMenu("Data User",FormUser.class)
                .subMenu("Profile",FormUserProfile.class)
                .subMenu("Pergantian Password",FormChangePassword.class),
            new Item("About", "about.svg"),
            new Item("Logout", "logout.svg")
        };
        
        MenuItem[] userMenu = new MenuItem[]{
            new Item.Label("MAIN"),
            new Item("Dashboard", "dashboard.svg", FormDashboard.class),
            new Item.Label("PROCESS"),
            new Item("Input Nilai", "input.svg",FormInputNilai.class),
            new Item("Perhitungan SAW", "spk.svg",FormPerhitunganSAW.class),
            new Item("Perhitungan SMART", "spk.svg",FormPerhitunganSMART.class),
            new Item("Hasil Perhitungan SAW", "result.svg",FormHasilSAW.class),
            new Item("Hasil Perhitungan SMART", "result.svg",FormHasilSMART.class),
            new Item.Label("REPORT"),
            new Item("Report", "report.svg")
                .subMenu("Report Kriteria",ReportKriteria.class)
                .subMenu("Report Sub Kriteria",ReportSubKriteria.class)
                .subMenu("Report Alternatif",ReportAlternatif.class)
                .subMenu("Report Nilai Alternatif",ReportNilaiAlternatif.class)
                .subMenu("Report Hasil Perhitungan SAW",ReportHasilSAW.class)
                .subMenu("Report Hasil Perhitungan SMART",ReportHasilSMART.class)
                .subMenu("Report Hasil Ranking",ReportRanking.class),
            new Item.Label("OTHER"),
            new Item("Management User", "user.svg")
                .subMenu("Data User",FormUser.class)
                .subMenu("Profile",FormUserProfile.class)
                .subMenu("Pergantian Password",FormChangePassword.class),
            new Item("About", "about.svg"),
            new Item("Logout", "logout.svg")
        };
        
        MenuItem[] menuToUse;
        switch (role) {
            case "ADMIN":
                menuToUse = adminMenu;
                break;
            case "USER":
                menuToUse = userMenu;
                break;
            default:
                menuToUse = new MenuItem[0];
                break;
        }
        
        simpleMenuOption.setMenuStyle(new MenuStyle() {
            @Override
            public void styleMenu(JComponent component) {
                component.putClientProperty(FlatClientProperties.STYLE, getDrawerBackgroundStyle());
            }

            @Override
            public void styleMenuItem(JButton menu, int[] index, boolean isMainItem) {
                menu.setForeground(Color.WHITE);
                menu.putClientProperty("Button.selectedBackground", Color.BLUE);
            }
        });

        simpleMenuOption.getMenuStyle().setDrawerLineStyleRenderer(new DrawerStraightDotLineStyle());
        simpleMenuOption.setMenuItemAutoSelectionMode(MenuOption.MenuItemAutoSelectionMode.SELECT_SUB_MENU_LEVEL);
        simpleMenuOption.addMenuEvent(new MenuEvent() {
            @Override
            public void selected(MenuAction action, int[] ints) {
                String menuName = action.getItem().getName();
                Class<?> itemClass = action.getItem().getItemClass();

                if ("About".equalsIgnoreCase(menuName)) {
                    action.consume();
                    FormManager.showAbout();
                    return;
                } else if ("Logout".equalsIgnoreCase(menuName)) {
                    action.consume();
                    FormManager.logout();
                    return;
                }

                handleFormAction(itemClass, action);
            }

            private void handleFormAction(Class<?> itemClass, MenuAction action) {
                if (itemClass == null || !Form.class.isAssignableFrom(itemClass)) {
                    action.consume();
                    return;
                }

                @SuppressWarnings("unchecked")
                Class<? extends Form> formClass = (Class<? extends Form>) itemClass;
                FormManager.showForm(AllForms.getForm(formClass));
            }
        });

        simpleMenuOption.setMenus(menuToUse)
                .setBaseIconPath(AppResources.ICON_BASE)
                .setIconScale(0.45f);

        return simpleMenuOption;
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
    
    private static String getDrawerBackgroundStyle(){
        return "background:@accentColor";
    }
    
}
