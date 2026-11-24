package com.spk.main;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.spk.utils.AppConfig;
import java.awt.BorderLayout;
import java.awt.Component;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JToolBar;
import javax.swing.Timer;
import net.miginfocom.swing.MigLayout;
import raven.modal.Drawer;
import raven.modal.demo.icons.SVGIconUIColor;

/**
 *
 * @author Kidou Code
 */
public class MainForm extends JPanel {

    private JPanel mainPanel;
    
    public MainForm() {
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap, insets 0, gap 0", "[fill]", "[][fill, grow][][]"));
        add(createHeader());
        add(createMain());
        add(new JSeparator(), "height 2!");
        add(createFooter());

    }

    private JPanel createHeader() {
        JPanel panel = new JPanel(new MigLayout("insets 3 3 3 140", "[]push[][]", "30!"));

        JToolBar toolbar = new JToolBar();
        JButton buttonDrawer = new JButton(new FlatSVGIcon("raven/modal/demo/icons/menu.svg", 0.5f));

        buttonDrawer.addActionListener((e) -> {
            if (Drawer.isOpen()) {
                Drawer.showDrawer();
            } else {
                Drawer.toggleMenuOpenMode();
            }
        });

        toolbar.add(buttonDrawer);
        
        panel.add(toolbar);
        return panel;
    }

    private JPanel createFooter() {
        JPanel panel = new JPanel(new MigLayout("insets 1 n 1 n, al trailing center, gapx 10, height 30!", "[]push[][]", "fill"));

        JLabel lbAppVersion = new JLabel(AppConfig.get("app.name") + " " + AppConfig.get("app.metode") + " " + AppConfig.get("app.version"));
        lbAppVersion.putClientProperty(FlatClientProperties.STYLE, "foreground:$Label.disabledForeground");
        lbAppVersion.setIcon(new SVGIconUIColor("raven/modal/demo/icons/git.svg", 1f, "Label.disabledForeground"));
        

        String javaVendor = System.getProperty("java.vendor");
        if (javaVendor.equals("Oracle Corporation")) {
            javaVendor = "";
        }

        String java = javaVendor + " v" + System.getProperty("java.version").trim();
        String st = "Running on: Java %s";
        JLabel lbJava = new JLabel(String.format(st, java));
        lbJava.putClientProperty(FlatClientProperties.STYLE, "foreground:$Label.disabledForeground");
        lbJava.setIcon(new SVGIconUIColor("raven/modal/demo/icons/java.svg", 1f, "Label.disabledForeground"));
        

        JLabel lbDate = new JLabel();
        lbDate.putClientProperty(FlatClientProperties.STYLE, "foreground:$Label.disabledForeground");
        Timer timer = new Timer(1, (e) -> {
            SimpleDateFormat df = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
            lbDate.setText(df.format(new Date()));
        });
        
        panel.add(lbAppVersion);
        panel.add(lbJava);
        panel.add(new JSeparator(JSeparator.VERTICAL));
        panel.add(lbDate);

        timer.start();
        return panel;
    }

    private Component createMain() {
        mainPanel = new JPanel(new BorderLayout());
        return mainPanel;
    }

    public void setForm(Form form) {
        mainPanel.removeAll();
        mainPanel.add(form);
        mainPanel.repaint();
        mainPanel.revalidate();

        if (mainPanel.getComponentOrientation().isLeftToRight() != form.getComponentOrientation().isLeftToRight()) {
            applyComponentOrientation(mainPanel.getComponentOrientation());
        }
    }

}
