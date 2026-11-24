package com.spk.form.input;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.spk.dao.AlternatifDAO;
import com.spk.dao.KriteriaDAO;
import com.spk.dao.NilaiDAO;
import com.spk.dao.SubKriteriaDAO;
import com.spk.main.Form;
import com.spk.model.Alternatif;
import com.spk.model.Kriteria;
import com.spk.model.Nilai;
import com.spk.model.SubKriteria;
import com.spk.service.AlternatifService;
import com.spk.service.KriteriaService;
import com.spk.service.NilaiService;
import com.spk.service.SubKriteriaService;
import static com.spk.utils.AlertUtils.getOptionAlert;
import com.spk.utils.AppResources;
import com.spk.utils.MessageModal;
import com.spk.utils.TabelUtils;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.component.SimpleModalBorder;
import raven.modal.option.Option;

public class FormInputNilai extends Form {

    private final AlternatifService servisAlternatif = new AlternatifDAO();
    private final KriteriaService servisKriteria = new KriteriaDAO();
    private final SubKriteriaService servisSubKriteria = new SubKriteriaDAO();
    private final NilaiService servisNilai = new NilaiDAO();

    private JComboBox<Alternatif> cbxAlternatif;

    private List<Kriteria> listKriteria;
    private List<JComboBox<SubKriteria>> comboSubKriteria = new ArrayList<>();

    private JPanel panelTableNilai;

    private JTable tblNilai;
    private DefaultTableModel modelNilai;

    private int idAlternatif;

    public FormInputNilai() {
        init();
    }

    @Override
    public void formOpen() {
        super.formOpen();

        removeAll();

        comboSubKriteria.clear();

        setLayout(new MigLayout("fillx, wrap","[fill]","[][][][][fill, grow]"));

        add(setInfo());

        JPanel panelSeparator = new JPanel(new MigLayout());
        panelSeparator.putClientProperty(FlatClientProperties.STYLE,"background:rgb(206,206,206)");

        add(panelSeparator, "growx, h 1px!");

        add(setButton());
        add(setPanelInput());
        add(setPanelTableNilai());

        revalidate();
        repaint();
    }

    private void init() {

        setLayout(new MigLayout("fillx, wrap", "[fill]", "[][][][][fill, grow]"));

        add(setInfo());

        JPanel panelSeparator = new JPanel(new MigLayout());

        panelSeparator.putClientProperty(FlatClientProperties.STYLE, "background:rgb(206,206,206)");

        add(panelSeparator, "growx, h 1px!");

        add(setButton());
        add(setPanelInput());
        add(setPanelTableNilai());
    }

    private JPanel setInfo() {
        JPanel panel = new JPanel(new MigLayout("fill", "[][]push[]"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10");

        JLabel imageLogo = new JLabel();
        imageLogo.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "input.svg", 0.4f));

        JLabel lbTItle = new JLabel("Input Nilai");
        lbTItle.putClientProperty(FlatClientProperties.STYLE, "font:bold 18");

        JLabel lbBreadcrumb = new JLabel("PROCESS > Input Nilai");
        lbBreadcrumb.putClientProperty(FlatClientProperties.STYLE, "font:14;foreground:rgb(120,120,120)");

        panel.add(imageLogo);
        panel.add(lbTItle);
        panel.add(lbBreadcrumb);
        return panel;
    }

    private JPanel setButton() {

        JPanel panel = new JPanel(new MigLayout("wrap", "[][][][]"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10");

        JButton btnSave = new JButton("Save");
        btnSave.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;" + "foreground:rgb(255,255,255)");
        btnSave.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "save_white.svg", 0.8f));
        btnSave.addActionListener(e -> {
            insertData();
        });

        JButton btnUpdate = new JButton("Update");
        btnUpdate.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "edit.svg", 0.4f));
        btnUpdate.addActionListener(e -> {
            updateData();
        });

        JButton btnDelete = new JButton("Delete");
        btnDelete.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "delete.svg", 0.4f));
        btnDelete.addActionListener(e -> {
            deleteData();
        });

        JButton btnReset = new JButton("Reset");
        btnReset.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "reset.svg", 0.4f));
        btnReset.addActionListener(e -> {
            resetForm();
        });

        panel.add(btnSave, "hmin 30,wmin 90");
        panel.add(btnUpdate, "hmin 30,wmin 90");
        panel.add(btnDelete, "hmin 30,wmin 90");
        panel.add(btnReset, "hmin 30,wmin 90");

        return panel;
    }

    private JPanel setPanelInput() {

        JPanel panel = new JPanel(new MigLayout("fill, wrap", "fill", "[][fill, grow]"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        panel.add(loadAlternatif());
        panel.add(loadKriteria());

        return panel;
    }

    private JPanel loadAlternatif() {

        JPanel panel = new JPanel(new MigLayout("fillx, wrap"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        DefaultComboBoxModel<Alternatif> model = new DefaultComboBoxModel<>();
        model.addElement(new Alternatif(0, "Pilih Alternatif"));

        List<Alternatif> list = servisAlternatif.getData(Integer.MAX_VALUE, 1);

        for (Alternatif a : list) {
            model.addElement(a);
        }

        cbxAlternatif = new JComboBox<>(model);

        panel.add(cbxAlternatif, "growx,hmin 30");

        return panel;
    }

    private JPanel loadKriteria() {

        JPanel panel = new JPanel(new MigLayout("fill, wrap 2", "[150][grow]"));

        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        listKriteria = servisKriteria.getData(Integer.MAX_VALUE, 1);

        comboSubKriteria.clear();

        for (Kriteria k : listKriteria) {

            panel.add(new JLabel(k.getNamaKriteria()), "gapy 10");

            JComboBox<SubKriteria> cbx = new JComboBox<>();

            DefaultComboBoxModel<SubKriteria> model =
                    new DefaultComboBoxModel<>();

            model.addElement(new SubKriteria(0, "-- Pilih Sub Kriteria --"));

            List<SubKriteria> listSub = servisSubKriteria.getByKriteria(k.getIdKriteria());

            for (SubKriteria s : listSub) {
                model.addElement(s);
            }

            cbx.setModel(model);

            comboSubKriteria.add(cbx);

            panel.add(cbx, "growx");
        }

        return panel;
    }

    private void insertData() {

        Alternatif alternatif = (Alternatif) cbxAlternatif.getSelectedItem();

        if (alternatif == null || alternatif.getIdAlternatif() == 0) {
            Toast.show(this, Toast.Type.INFO, "Silakan pilih alternatif terlebih dahulu", getOptionAlert());
            return;
        }

        List<Nilai> listNilai = new ArrayList<>();

        for (int i = 0; i < listKriteria.size(); i++) {

            SubKriteria sub =
                    (SubKriteria) comboSubKriteria.get(i).getSelectedItem();

            if (sub == null || sub.getIdSubKriteria() == 0) {

                Toast.show(this, Toast.Type.INFO, "Semua sub kriteria harus dipilih", getOptionAlert());

                return;
            }

            Nilai nilai = new Nilai();

            nilai.setAlternatif(alternatif);
            nilai.setKriteria(listKriteria.get(i));
            nilai.setSubKriteria(sub);

            listNilai.add(nilai);
        }

        if (servisNilai.isNilaiExist(alternatif.getIdAlternatif())) {

            Toast.show(this, Toast.Type.WARNING, "Alternatif ini sudah memiliki nilai", getOptionAlert());

            return;
        }

        servisNilai.insertBatch(listNilai);

        Toast.show(this, Toast.Type.SUCCESS, "Data berhasil disimpan", getOptionAlert());

        updateTableNilai();

        resetForm();
    }

    private void updateData() {

        Alternatif alternatif = (Alternatif) cbxAlternatif.getSelectedItem();

        if (alternatif == null || alternatif.getIdAlternatif() == 0) {
            Toast.show(this,Toast.Type.INFO,"Silakan pilih alternatif terlebih dahulu",getOptionAlert());
            return;
        }

        List<Nilai> listNilai = new ArrayList<>();

        for (int i = 0; i < listKriteria.size(); i++) {

            SubKriteria sub =
                    (SubKriteria) comboSubKriteria.get(i).getSelectedItem();

            if (sub == null || sub.getIdSubKriteria() == 0) {

                Toast.show(this,Toast.Type.INFO,"Semua sub kriteria harus dipilih",getOptionAlert());
                return;
            }

            Nilai nilai = new Nilai();

            nilai.setAlternatif(alternatif);
            nilai.setKriteria(listKriteria.get(i));
            nilai.setSubKriteria(sub);

            listNilai.add(nilai);
        }

        servisNilai.updateBatch(listNilai);

        Toast.show(this,Toast.Type.SUCCESS,"Data berhasil diperbarui",getOptionAlert());

        updateTableNilai();

        resetForm();
    }

    private void deleteData() {

        int selectedRow = tblNilai.getSelectedRow();

        if (selectedRow == -1) {
            Toast.show(this,Toast.Type.INFO,"Pilih alternatif yang akan dihapus",getOptionAlert());
            return;
        }

        String namaAlternatif =
                modelNilai.getValueAt(selectedRow, 0).toString();

        for (Alternatif alt : servisAlternatif.getData(Integer.MAX_VALUE, 1)) {

            if (alt.getNamaPelanggan().equals(namaAlternatif)) {

                idAlternatif = alt.getIdAlternatif();
                break;
            }

        }

        String message = "Are you sure you want to delete this data ?";
        String title = "Confirmation";

        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);

        ModalDialog.showModal(
                this,
                new MessageModal(
                        MessageModal.Type.INFO,
                        message,
                        title,
                        SimpleModalBorder.YES_NO_OPTION,
                        (controller, action) -> {

                    if (action == SimpleModalBorder.YES_OPTION) {

                        servisNilai.deleteByAlternatif(idAlternatif);

                        Toast.show(this,Toast.Type.SUCCESS,"Data berhasil dihapus",getOptionAlert());

                        updateTableNilai();
                        resetForm();

                    }

                }),
                option
        );

    }

    private void resetForm() {

        if (cbxAlternatif.getItemCount() > 0) {
            cbxAlternatif.setSelectedIndex(0);
        }

        cbxAlternatif.setEnabled(true);

        for (JComboBox<SubKriteria> cbx : comboSubKriteria) {

            if (cbx.getItemCount() > 0) {
                cbx.setSelectedIndex(0);
            }

        }

        tblNilai.clearSelection();

    }

    private JPanel setPanelTableNilai() {

        panelTableNilai = new JPanel(
                new MigLayout("fillx, wrap, insets 10")
        );

        panelTableNilai.putClientProperty(FlatClientProperties.STYLE,"arc:10;background:rgb(255,255,255)");

        modelNilai = new DefaultTableModel();

        modelNilai.addColumn("Alternatif");

        listKriteria = servisKriteria.getData(Integer.MAX_VALUE, 1);

        for (Kriteria k : listKriteria) {
            modelNilai.addColumn(k.getNamaKriteria());
        }

        tblNilai = new JTable(modelNilai);

        JScrollPane scroll = new JScrollPane(tblNilai);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        panelTableNilai.add(scroll, "grow");

        updateTableNilai();

        tblNilai.getSelectionModel().addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting() &&
                     tblNilai.getSelectedRow() != -1) {

                int row = tblNilai.getSelectedRow();

                String namaAlternatif =
                        modelNilai.getValueAt(row, 0).toString();

                for (Alternatif alt : servisAlternatif.getData(Integer.MAX_VALUE, 1)) {

                    if (alt.getNamaPelanggan().equals(namaAlternatif)) {

                        loadDataAlternatifKeForm(alt);
                        break;

                    }

                }

            }

        });

        TabelUtils.setColumnWidths(tblNilai,new int[]{0},new int[]{250});
        TabelUtils.setHeaderAlignment(tblNilai,new int[]{0},new int[]{JLabel.LEFT},JLabel.LEFT);

        tblNilai.putClientProperty(FlatClientProperties.STYLE, "" +
                 "showHorizontalLines:true;" +
                 "intercellSpacing:0,1");

        return panelTableNilai;
    }

    private void updateTableNilai() {

        modelNilai.setRowCount(0);

        List<Alternatif> alternatifList =
                servisAlternatif.getData(Integer.MAX_VALUE, 1);

        for (Alternatif alternatif : alternatifList) {

            List<Nilai> nilaiList =
                    servisNilai.getNilaiByAlternatif(
                            alternatif.getIdAlternatif());

            if (nilaiList.isEmpty()) {
                continue;
            }

            Object[] row = new Object[listKriteria.size() + 1];

            row[0] = alternatif.getNamaPelanggan();

            for (Nilai n : nilaiList) {

                for (int i = 0; i < listKriteria.size(); i++) {

                    if (listKriteria.get(i).getIdKriteria() ==
                             n.getKriteria().getIdKriteria()) {

                        row[i + 1] =
                                n.getSubKriteria()
                                        .getNamaSubKriteria();

                        break;
                    }

                }

            }

            modelNilai.addRow(row);

        }

    }

    private void loadDataAlternatifKeForm(Alternatif alternatif) {

        cbxAlternatif.setSelectedItem(alternatif);
        cbxAlternatif.setEnabled(false);

        List<Nilai> listNilai = servisNilai.getNilaiByAlternatif(alternatif.getIdAlternatif());

        for (JComboBox<SubKriteria> cbx : comboSubKriteria) {
            cbx.setSelectedIndex(0);
        }

        for (Nilai nilai : listNilai) {

            int idKriteria = nilai.getKriteria().getIdKriteria();

            for (int i = 0; i < listKriteria.size(); i++) {

                if (listKriteria.get(i).getIdKriteria() == idKriteria) {

                    JComboBox<SubKriteria> combo = comboSubKriteria.get(i);

                    for (int j = 0; j < combo.getItemCount(); j++) {

                        SubKriteria sub = combo.getItemAt(j);

                        if (sub.getIdSubKriteria() ==
                                 nilai.getSubKriteria().getIdSubKriteria()) {

                            combo.setSelectedIndex(j);
                            break;
                        }
                    }

                    break;
                }
            }
        }
    }
}
