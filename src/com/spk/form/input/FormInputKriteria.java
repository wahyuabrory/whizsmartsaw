package com.spk.form.input;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.spk.dao.KriteriaDAO;
import com.spk.form.FormKriteria;
import com.spk.model.Kriteria;
import com.spk.service.KriteriaService;
import static com.spk.utils.AlertUtils.getOptionAlert;
import com.spk.utils.AppResources;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ItemEvent;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;

public class FormInputKriteria extends JPanel{

    private JTextField txtKodeKriteria, txtNamaKriteria, txtBobot;
    private JComboBox cbxSifat;
    private JButton btnSave, btnCancel;
   
    private final KriteriaService service = new KriteriaDAO();
    private final Kriteria model;
    private final FormKriteria formKriteria;
    private int idKriteria;
    
    public FormInputKriteria(Kriteria model, FormKriteria formKriteria) {
        init();
        
        this.model = model;
        this.formKriteria = formKriteria;
        if(model != null){
            loadData();
        }else{
            generateKodeKriteria();
        }
    }

    private void init() {
        setLayout(new MigLayout("fillx, insets 5 30 5 30, wrap 2, gap 20, width 400","[50][fill, grow]"));
        this.putClientProperty(FlatClientProperties.STYLE, "background:rgb(255,255,255)");
        
        txtKodeKriteria = new JTextField();
        txtKodeKriteria.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan kode kriteria");
        txtKodeKriteria.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        
        txtNamaKriteria = new JTextField();
        txtNamaKriteria.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan nama kriteria");
        txtNamaKriteria.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        
        txtBobot = new JTextField();
        txtBobot.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan jumlah bobot");
        txtBobot.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        txtBobot.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyTyped(java.awt.event.KeyEvent evt) {
                char c = evt.getKeyChar();
                if (!Character.isDigit(c) && c != '.') {
                    evt.consume();
                }
            }
        });

        cbxSifat = new JComboBox();
        initComboItem(cbxSifat);
        setColorCbx();
        
        btnSave = new JButton("Save");
        btnSave.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255)");
        btnSave.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "save_white.svg",0.8f));
        btnSave.setIconTextGap(5);
        btnSave.addActionListener((e) -> {
            if(model == null){
                insertData();
            }else{
                updateData();
            }
        });
        
        btnCancel = new JButton("Cancel");
        btnCancel.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "cancel.svg",0.4f));
        btnCancel.setIconTextGap(5);
        btnCancel.addActionListener((e) -> {
            if(model == null){
                ModalDialog.closeModal("form input");
            }else{
                ModalDialog.closeModal("form update");
            }
        });
        
        add(createSeparator(),"span, growx, height 2!");
        add(new JLabel("Kode Kriteria"),"align right");
        add(txtKodeKriteria);
        add(new JLabel("Nama Kriteria"),"align right");
        add(txtNamaKriteria);
        add(new JLabel("Bobot"),"align right");
        add(txtBobot);
        add(new JLabel("Sifat"),"align right");
        add(cbxSifat,"hmin 30");
        add(createSeparator(),"span, growx, height 2!");
        add(btnSave,"span, split 2, align center, sg btn, hmin 30");
        add(btnCancel,"sg btn, hmin 30");
    }
    
    private void initComboItem(JComboBox cbxRole) {
        cbxRole.addItem("Pilih Sifat");
        cbxRole.addItem("Benefit");
        cbxRole.addItem("Cost");
    }
    
    private void setColorBasedOnSelection(){
        if(cbxSifat.getSelectedItem().equals("Pilih Sifat")){
            cbxSifat.putClientProperty(FlatClientProperties.STYLE, "foreground:$Label.disabledForeground");
        }else{
            cbxSifat.putClientProperty(FlatClientProperties.STYLE, "foreground:$Textfield.foreground");
        }
    }
    
    private void setColorCbx(){
        cbxSifat.addItemListener((e) -> {
            if(e.getStateChange() == ItemEvent.SELECTED){
                setColorBasedOnSelection();
            }
        });
        
        cbxSifat.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                setColorBasedOnSelection();
            }
        });
        
        setColorBasedOnSelection();
    }
    
    private JSeparator createSeparator(){
        JSeparator separator = new JSeparator();
        separator.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(206,206,206)");
        return separator;
    }

    private void generateKodeKriteria() {
        txtKodeKriteria.setText(service.generateKodeKriteria());
        txtKodeKriteria.setEditable(false);
    }

    private boolean validasiInput(boolean isUpdate){
        boolean valid = false;
        String namaKriteria = txtNamaKriteria.getText().trim();
        String currentNamaKriteria = isUpdate ? model.getNamaKriteria(): null;
        
        if(txtNamaKriteria.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Nama kriteria tidak boleh kosong", getOptionAlert());
        }else if(txtBobot.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Bobot tidak boleh kosong", getOptionAlert());
        }else if(cbxSifat.getSelectedItem().equals("Pilih Sifat")){
            Toast.show(this, Toast.Type.INFO, "Silahkan pilih sifat", getOptionAlert());
        }else{
            if(isUpdate && namaKriteria.equals(currentNamaKriteria)){
                valid = true;
            }else{
                Kriteria modelKriteria = new Kriteria();
                modelKriteria.setNamaKriteria(namaKriteria);

                if(service.validasiNamaKriteria(modelKriteria)){
                    valid = true;
                }else{
                    Toast.show(this, Toast.Type.WARNING, "Nama kriteria sudah ada\nSilahkan masukkan nama kriteria yang berbeda",getOptionAlert());
                }
            }
        }
        
        return valid;
    }
    
    private void insertData(){
        if(validasiInput(false)){
            String kodeKriteria = txtKodeKriteria.getText();
            String namaKriteria = txtNamaKriteria.getText();
            double bobot        = Double.parseDouble(txtBobot.getText());
            String sifat        = cbxSifat.getSelectedItem().toString();
            
            Kriteria modelKriteria = new Kriteria();
            modelKriteria.setKodeKriteria(kodeKriteria);
            modelKriteria.setNamaKriteria(namaKriteria);
            modelKriteria.setBobot(bobot);
            modelKriteria.setSifat(sifat);
            
            service.insertData(modelKriteria);
            Toast.show(this, Toast.Type.SUCCESS, "Data berhasil ditambahkan", getOptionAlert());
            
            formKriteria.refreshTable();
            resetForm();
            generateKodeKriteria();
        }
    }

    private void loadData() {
        btnSave.setText("Update");
        
        idKriteria = model.getIdKriteria();
        txtKodeKriteria.setText(model.getKodeKriteria());
        txtNamaKriteria.setText(model.getNamaKriteria());
        txtBobot.setText(String.valueOf((int) model.getBobot()));
        cbxSifat.setSelectedItem(model.getSifat());
        
        txtKodeKriteria.setEditable(false);
    }
    
    private void updateData() {
        if(validasiInput(true)){
            String kodeKriteria = txtKodeKriteria.getText();
            String namaKriteria = txtNamaKriteria.getText();
            double bobot        = Double.parseDouble(txtBobot.getText());
            String sifat        = cbxSifat.getSelectedItem().toString();
            
            Kriteria modelKriteria = new Kriteria();
            modelKriteria.setIdKriteria(idKriteria);
            modelKriteria.setKodeKriteria(kodeKriteria);
            modelKriteria.setNamaKriteria(namaKriteria);
            modelKriteria.setBobot(bobot);
            modelKriteria.setSifat(sifat);
            
            service.updateData(modelKriteria);
            Toast.show(this, Toast.Type.SUCCESS, "Data berhasil diperbarui", getOptionAlert());
            
            formKriteria.refreshTable();
            resetForm();
            ModalDialog.closeModal("form update");
        }
    }

    private void resetForm() {
        txtKodeKriteria.setText("");
        txtNamaKriteria.setText("");
        txtBobot.setText("");
        cbxSifat.setSelectedIndex(0);
    }
    
}
