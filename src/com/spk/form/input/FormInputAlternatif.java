package com.spk.form.input;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.spk.dao.AlternatifDAO;
import com.spk.form.FormAlternatif;
import com.spk.model.Alternatif;
import com.spk.service.AlternatifService;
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

public class FormInputAlternatif extends JPanel{

    private JTextField txtKodeAlternatif, txtNamaPelanggan, txtKontak, txtAlamat;
    private JButton btnSave, btnCancel;
   
    private final AlternatifService service = new AlternatifDAO();
    private final Alternatif model;
    private final FormAlternatif formAlternatif;
    private int idAlternatif;
    
    public FormInputAlternatif(Alternatif model, FormAlternatif formAlternatif) {
        init();
        
        this.model = model;
        this.formAlternatif = formAlternatif;
        if(model != null){
            loadData();
        }else{
            generateKodeAlternatif();
        }
    }

    private void init() {
        setLayout(new MigLayout("fillx, insets 5 30 5 30, wrap 2, gap 20, width 400","[50][fill, grow]"));
        this.putClientProperty(FlatClientProperties.STYLE, "background:rgb(255,255,255)");
        
        txtKodeAlternatif = new JTextField();
        txtKodeAlternatif.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan kode alternatif");
        txtKodeAlternatif.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        
        txtNamaPelanggan = new JTextField();
        txtNamaPelanggan.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan nama pelanggan");
        txtNamaPelanggan.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        
        txtKontak = new JTextField();
        txtKontak.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan kontak");
        txtKontak.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        
        txtAlamat = new JTextField();
        txtAlamat.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan alamat");
        txtAlamat.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        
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
        add(new JLabel("Kode Alternatif"),"align right");
        add(txtKodeAlternatif);
        add(new JLabel("Nama Pelanggan"),"align right");
        add(txtNamaPelanggan);
        add(new JLabel("Kontak"),"align right");
        add(txtKontak);
        add(new JLabel("Alamat"),"align right");
        add(txtAlamat,"hmin 30");
        add(createSeparator(),"span, growx, height 2!");
        add(btnSave,"span, split 2, align center, sg btn, hmin 30");
        add(btnCancel,"sg btn, hmin 30");
    }
    
    private void initComboItem(JComboBox cbxRole) {
        cbxRole.addItem("Pilih Kategori");
        cbxRole.addItem("Bintang 1");
        cbxRole.addItem("Bintang 2");
        cbxRole.addItem("Bintang 3");
        cbxRole.addItem("Bintang 4");
        cbxRole.addItem("Bintang 5");
    }
    
    private JSeparator createSeparator(){
        JSeparator separator = new JSeparator();
        separator.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(206,206,206)");
        return separator;
    }

    private void generateKodeAlternatif() {
        txtKodeAlternatif.setText(service.generateKodeAlternatif());
        txtKodeAlternatif.setEditable(false);
    }

    private boolean validasiInput(){
        boolean valid = false;
        
        if(txtNamaPelanggan.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Nama alternatif tidak boleh kosong", getOptionAlert());
        }else if(txtKontak.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Kontak tidak boleh kosong", getOptionAlert());
        }else if(txtAlamat.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Alamat tidak boleh kosong", getOptionAlert());
        }else{
            valid = true;
        }
        
        return valid;
    }
    
    private void insertData(){
        if(validasiInput()){
            String kodeAlternatif   = txtKodeAlternatif.getText();
            String namaPelanggan    = txtNamaPelanggan.getText();
            String kontak           = txtKontak.getText();
            String alamat           = txtAlamat.getText();
            
            Alternatif modelAlternatif = new Alternatif();
            modelAlternatif.setKodeAlternatif(kodeAlternatif);
            modelAlternatif.setNamaPelanggan(namaPelanggan);
            modelAlternatif.setKontak(kontak);
            modelAlternatif.setAlamat(alamat);
            
            service.insertData(modelAlternatif);
            Toast.show(this, Toast.Type.SUCCESS, "Data berhasil ditambahkan", getOptionAlert());
            
            formAlternatif.refreshTable();
            resetForm();
            generateKodeAlternatif();
        }
    }

    private void loadData() {
        btnSave.setText("Update");
        
        idAlternatif = model.getIdAlternatif();
        txtKodeAlternatif.setText(model.getKodeAlternatif());
        txtNamaPelanggan.setText(model.getNamaPelanggan());
        txtKontak.setText(model.getKontak());
        txtAlamat.setText(model.getAlamat());
                
        txtKodeAlternatif.setEditable(false);
    }
    
    private void updateData() {
        if(validasiInput()){
            String kodeAlternatif = txtKodeAlternatif.getText();
            String namaPelanggan = txtNamaPelanggan.getText();
            String kontak           = txtKontak.getText();
            String alamat           = txtAlamat.getText();
            
            Alternatif modelAlternatif = new Alternatif();
            modelAlternatif.setIdAlternatif(idAlternatif);
            modelAlternatif.setKodeAlternatif(kodeAlternatif);
            modelAlternatif.setNamaPelanggan(namaPelanggan);
            modelAlternatif.setKontak(kontak);
            modelAlternatif.setAlamat(alamat);
            
            service.updateData(modelAlternatif);
            Toast.show(this, Toast.Type.SUCCESS, "Data berhasil diperbarui", getOptionAlert());
            
            formAlternatif.refreshTable();
            resetForm();
            ModalDialog.closeModal("form update");
        }
    }

    private void resetForm() {
        txtKodeAlternatif.setText("");
        txtNamaPelanggan.setText("");
        txtKontak.setText("");
        txtAlamat.setText("");
    }
    
}
