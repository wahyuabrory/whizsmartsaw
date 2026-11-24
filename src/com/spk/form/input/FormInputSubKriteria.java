package com.spk.form.input;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.spk.dao.KriteriaDAO;
import com.spk.dao.SubKriteriaDAO;
import com.spk.form.FormSubKriteria;
import com.spk.model.Kriteria;
import com.spk.model.SubKriteria;
import com.spk.service.KriteriaService;
import com.spk.service.SubKriteriaService;
import static com.spk.utils.AlertUtils.getOptionAlert;
import com.spk.utils.AppResources;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ItemEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;

public class FormInputSubKriteria extends JPanel{

    private JTextField txtNamaSubKriteria, txtNilai;
    private JComboBox cbxKriteria;
    private JButton btnSave, btnCancel;
   
    private final KriteriaService serviceKriteria = new KriteriaDAO();
    private final SubKriteriaService service = new SubKriteriaDAO();
        
    private final SubKriteria model;
    private final FormSubKriteria formSubKriteria;
    private int idSubKriteria;
    
    public FormInputSubKriteria(SubKriteria model, FormSubKriteria formSubKriteria) {
        init();
        
        this.model = model;
        this.formSubKriteria = formSubKriteria;
        if(model != null){
            loadData();
        }
    }

    private void init() {
        setLayout(new MigLayout("fillx, insets 5 30 5 30, wrap 2, gap 20, width 400","[50][fill, grow]"));
        this.putClientProperty(FlatClientProperties.STYLE, "background:rgb(255,255,255)");
        
        cbxKriteria = new JComboBox<>();
        loadKriteria();
        
        txtNamaSubKriteria = new JTextField();
        txtNamaSubKriteria.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan nama sub kriteria");
        txtNamaSubKriteria.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        
        txtNilai = new JTextField();
        txtNilai.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan jumlah nilai");
        txtNilai.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        txtNilai.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyTyped(java.awt.event.KeyEvent evt) {
                char c = evt.getKeyChar();
                if (!Character.isDigit(c) && c != '.') {
                    evt.consume();
                }
            }
            
            @Override
            public void keyPressed(KeyEvent e) {
                if(e.getKeyCode() == KeyEvent.VK_ENTER){
                    insertData();
                }
            }
        });
        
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
        add(new JLabel("Nama Kriteria"),"align right");
        add(cbxKriteria,"hmin 30");
        add(new JLabel("Nama Sub Kriteria"),"align right");
        add(txtNamaSubKriteria);
        add(new JLabel("Nilai"),"align right");
        add(txtNilai);
        add(createSeparator(),"span, growx, height 2!");
        add(btnSave,"span, split 2, align center, sg btn, hmin 30");
        add(btnCancel,"sg btn, hmin 30");
    }
    
    private void loadKriteria() {
        cbxKriteria.removeAllItems();
        cbxKriteria.addItem(new Kriteria(0, "Pilih Kriteria"));
        List<Kriteria> krt = serviceKriteria.getData(Integer.MAX_VALUE, 1);
        for (Kriteria k : krt) {
            cbxKriteria.addItem(k);
        }
    }
    
    private JSeparator createSeparator(){
        JSeparator separator = new JSeparator();
        separator.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(206,206,206)");
        return separator;
    }

    private boolean validasiInput(boolean isUpdate){
        boolean valid = false;
        String namaSubKriteria = txtNamaSubKriteria.getText().trim();
        String currentNamaSubKriteria = isUpdate ? model.getNamaSubKriteria(): null;
        
        if(cbxKriteria.getSelectedIndex() == 0){
            Toast.show(this, Toast.Type.INFO, "Silahkan pilih kriteria", getOptionAlert());
        }else if(txtNamaSubKriteria.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Nama sub kriteria tidak boleh kosong", getOptionAlert());
        }else if(txtNilai.getText().trim().isEmpty()){
            Toast.show(this, Toast.Type.INFO, "Nilai tidak boleh kosong", getOptionAlert());
        }else {
            if(isUpdate && namaSubKriteria.equals(currentNamaSubKriteria)){
                valid = true;
            }else{
                SubKriteria modelSubKriteria = new SubKriteria();
                modelSubKriteria.setNamaSubKriteria(namaSubKriteria);

                if(service.validasiNamaSubKriteria(modelSubKriteria)){
                    valid = true;
                }else{
                    Toast.show(this, Toast.Type.WARNING, "Nama sub kriteria sudah ada\nSilahkan masukkan nama sub kriteria yang berbeda",getOptionAlert());
                }
            }
        }
        
        return valid;
    }
    
    private void insertData(){
        if(validasiInput(false)){
            String namaSubKriteria  = txtNamaSubKriteria.getText();
            double nilai            = Double.parseDouble(txtNilai.getText());
            
            SubKriteria modelSubKriteria = new SubKriteria();
            modelSubKriteria.setKriteria((Kriteria) cbxKriteria.getSelectedItem());
            modelSubKriteria.setNamaSubKriteria(namaSubKriteria);
            modelSubKriteria.setNilai(nilai);
            
            service.insertData(modelSubKriteria);
            Toast.show(this, Toast.Type.SUCCESS, "Data berhasil ditambahkan", getOptionAlert());
            
            formSubKriteria.refreshTable();
            resetForm();
            cbxKriteria.requestFocus();
        }
    }

    private void loadData() {
        btnSave.setText("Update");
        
        idSubKriteria = model.getIdSubKriteria();
        cbxKriteria.setSelectedItem(model.getKriteria());
        txtNamaSubKriteria.setText(model.getNamaSubKriteria());
        txtNilai.setText(String.valueOf(model.getNilai()).replaceAll(".0", ""));
        
        cbxKriteria.setEnabled(false);
    }
    
    private void updateData() {
        if(validasiInput(true)){
            String namaSubKriteria  = txtNamaSubKriteria.getText();
            double nilai            = Double.parseDouble(txtNilai.getText());
            
            SubKriteria modelSubKriteria = new SubKriteria();
            modelSubKriteria.setIdSubKriteria(idSubKriteria);
            modelSubKriteria.setKriteria((Kriteria) cbxKriteria.getSelectedItem());
            modelSubKriteria.setNamaSubKriteria(namaSubKriteria);
            modelSubKriteria.setNilai(nilai);
            
            service.updateData(modelSubKriteria);
            Toast.show(this, Toast.Type.SUCCESS, "Data berhasil diperbarui", getOptionAlert());
            
            formSubKriteria.refreshTable();
            resetForm();
            ModalDialog.closeModal("form update");
        }
    }

    private void resetForm() {
        cbxKriteria.setSelectedIndex(0);
        txtNamaSubKriteria.setText("");
        txtNilai.setText("");
    }
}
