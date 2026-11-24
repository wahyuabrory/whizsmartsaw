package com.spk.auth;

import com.spk.dao.UserDAO;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.spk.main.Form;
import com.spk.main.FormManager;
import com.spk.model.User;
import com.spk.service.UserService;
import static com.spk.utils.AlertUtils.getOptionAlert;
import com.spk.utils.AppConfig;
import com.spk.utils.AppResources;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.extras.AvatarIcon;
import raven.modal.Toast;

/**
 *
 * @author Kidou Code
 */
public class FormLogin extends Form{
    
    private Runnable onRegisterClicked;
    
    private JLabel imageLogo;
    private JPanel mainPanel;
    private JPanel panelForm;
    
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JButton btnLogin, btnRegister;

    private final UserService servis = new UserDAO();
    
    public FormLogin() {
        init();
        setActionButton();
    }
    
    private void init(){
        setLayout(new MigLayout("fillx, insets 20","[center]","[center]"));
        
        mainPanel = new JPanel(new MigLayout("insets 50","[][]","[fill][grow]"));
        mainPanel.putClientProperty(FlatClientProperties.STYLE, "arc:20;background:@accentColor");
        mainPanel.setOpaque(false);
        
        JPanel panelLogo = new JPanel(new MigLayout("fill", "[center]", "[center]"));
        panelLogo.setOpaque(false);
        
        imageLogo = new JLabel();
        AvatarIcon icon = new AvatarIcon(getClass().getResource("/com/spk/assets/Logo_White.png"), 210, 150, 0);
        imageLogo.setIcon(icon);
        
        JLabel lbTitleLogo = new JLabel(AppConfig.get("app.name"));
        lbTitleLogo.putClientProperty(FlatClientProperties.STYLE, ""
                + "foreground:rgb(255,255,255);"
                + "font:bold +14 Roboto");
        
        JLabel lbDetail = new JLabel(AppConfig.get("app.description"));
        lbDetail.putClientProperty(FlatClientProperties.STYLE, ""
                + "foreground:rgb(255,255,255);"
                + "font:+10 Roboto");
        
        JLabel lbMetode = new JLabel(AppConfig.get("app.metode"));
        lbMetode.putClientProperty(FlatClientProperties.STYLE, ""
                + "foreground:rgb(255,255,255);"
                + "font:bold +10 Roboto");
        
        JPanel group = new JPanel(new MigLayout("wrap", "300, center", "[]10[]5[]"));
        group.setOpaque(false);
        group.add(imageLogo);
        group.add(lbTitleLogo);
        group.add(lbDetail);
        group.add(lbMetode);
        
        panelLogo.add(group,"gapx 30");
        
        panelForm = new JPanel(new MigLayout("wrap, insets 20","fill, 200:250"));
        panelForm.putClientProperty(FlatClientProperties.STYLE, "arc:20;background:rgb(255,255,255)");
        panelForm.setOpaque(false);
        
        JLabel lbTitleForm = new JLabel("Login",JLabel.CENTER);
        lbTitleForm.putClientProperty(FlatClientProperties.STYLE, "foreground:@accentColor;font:bold +10");
        
        JLabel lbDescription = new JLabel("Please sign in to access your dashboard",JLabel.CENTER);
        lbDescription.putClientProperty(FlatClientProperties.STYLE, "foreground:@accentColor");
        
        JLabel lbUsername = new JLabel("Username");
        lbUsername.putClientProperty(FlatClientProperties.STYLE, "foreground:@accentColor");
        
        txtUsername = new JTextField();
        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Username");
        txtUsername.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                new FlatSVGIcon(AppResources.ICON_BASE + "username.svg", 20, 20));
        txtUsername.putClientProperty(FlatClientProperties.STYLE, "arc:10");
        
        JLabel lbPassword = new JLabel("Password");
        lbPassword.putClientProperty(FlatClientProperties.STYLE, "foreground:@accentColor");
        
        txtPassword = new JPasswordField();
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Password");
        txtPassword.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                new FlatSVGIcon(AppResources.ICON_BASE + "password.svg", 20, 20));
        txtPassword.putClientProperty(FlatClientProperties.STYLE, ""
                + "arc:10;"
                + "showRevealButton:true;"
                + "showCapsLock:true");
        
        btnLogin = new JButton("Login");
        btnLogin.putClientProperty(FlatClientProperties.STYLE, ""
                + "foreground:rgb(255,255,255);"
                + "background:@accentColor;"
                + "arc:10;"
                + "borderWidth:0;"
                + "focusWidth:0;"
                + "innerFocusWidth:0;"
                + "font:bold 16");
        btnLogin.addActionListener((e) -> {
            doLogin();
        });
        
        btnRegister = new JButton("Sign Up");
        btnRegister.setBorderPainted(false);
        btnRegister.putClientProperty(FlatClientProperties.STYLE, "foreground:$Label.secondary.foreground");
        btnRegister.addActionListener((e) -> {
            if (servis.isUserExists()) {
                Toast.show(this, Toast.Type.INFO, 
                    "Application registration is restricted to admin only", 
                    getOptionAlert());
            } else {
                if (onRegisterClicked != null) {
                    onRegisterClicked.run();
                }
            }
        });
        
        panelForm.add(lbTitleForm);
        panelForm.add(lbDescription);
        panelForm.add(lbUsername,"gapy 8");
        panelForm.add(txtUsername,"hmin 30");
        panelForm.add(lbPassword,"gapy 8");
        panelForm.add(txtPassword,"hmin 30");
        panelForm.add(btnLogin,"hmin 30, gapy 15");
        panelForm.add(new JSeparator(), "gapy 15 15");
        panelForm.add(new JLabel("Don't have an account ?"), "split 2,gapx push n");
        panelForm.add(btnRegister, "gapx n push");
        
        mainPanel.add(panelForm);
        mainPanel.add(panelLogo);
        
        add(mainPanel);
    }
    
    public void setOnRegisterClicked(Runnable action) {
        this.onRegisterClicked = action;
    }
    
    private void setActionButton(){
        txtUsername.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if(e.getKeyCode() == KeyEvent.VK_ENTER){
                    doLogin();
                }
            }
        });
        
        txtPassword.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if(e.getKeyCode() == KeyEvent.VK_ENTER){
                    doLogin();
                }
            }
        });
    }
    
    private boolean validasiInput(){
        boolean valid = false;
        
        if(txtUsername.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Please enter the username", getOptionAlert());
            txtUsername.putClientProperty("JComponent.outline", "error");
        }else if(txtPassword.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Please enter the password", getOptionAlert());
            txtPassword.putClientProperty("JComponent.outline", "error");
        }else{
            valid = true;
            txtUsername.putClientProperty("JComponent.outline", null);
            txtPassword.putClientProperty("JComponent.outline", null);
        }
        
        return valid;
    }
    
    private void doLogin(){
        if(validasiInput() == true){
            String username = txtUsername.getText();
            String password = txtPassword.getText();
            
            User modelUser = new User();
            modelUser.setUsername(username);
            modelUser.setPassword(password);
            
            User user = servis.login(modelUser);
            if(user != null){
                FormManager.login(user);
                resetForm();
            }else{
                Toast.show(this, Toast.Type.ERROR, "Incorrect username or password. Please try again", getOptionAlert());
            }
        }
    }
    
    private void resetForm() {
        txtUsername.setText("");
        txtPassword.setText("");
    }
}
