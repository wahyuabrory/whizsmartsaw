package com.spk.main;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLaf;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.File;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.UIManager;
import raven.modal.demo.utils.DemoPreferences;

/**
 *
 * @author Kidou Code
 */
public class Main extends JFrame{
    
    public Main(){
        init();
        setIconImage(new ImageIcon(getClass().getResource("/com/spk/assets/Logo_White.png")).getImage());
    }
    
    private void init(){
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        getRootPane().putClientProperty(FlatClientProperties.FULL_WINDOW_CONTENT, true);
        
        FormManager.install(this);
        setSize(new Dimension(1366, 900));
        setLocationRelativeTo(null);
    }
    
    public static void main(String[] args) {
        DemoPreferences.init();
        FlatLaf.registerCustomDefaultsSource("com.spk.themes");
        
        try {
            Font poppins = Font.createFont(
                Font.TRUETYPE_FONT,
                new File("resources/fonts/Poppins-Regular.ttf")
            ).deriveFont(Font.PLAIN, 12f);

            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(poppins);

            UIManager.put("defaultFont", poppins);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        DemoPreferences.setupLaf();
        EventQueue.invokeLater(() -> {
            new Main().setVisible(true);
        });
    }
}
