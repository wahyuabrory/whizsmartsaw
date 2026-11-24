package com.spk.form;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.spk.dao.AlternatifDAO;
import com.spk.dao.HasilSAWDAO;
import com.spk.dao.KriteriaDAO;
import com.spk.dao.NilaiDAO;
import com.spk.main.Form;
import com.spk.model.Alternatif;
import com.spk.model.HasilSAW;
import com.spk.model.Kriteria;
import com.spk.model.Nilai;
import com.spk.model.RankingSAW;
import com.spk.service.AlternatifService;
import com.spk.service.KriteriaService;
import com.spk.service.NilaiService;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import net.miginfocom.swing.MigLayout;
import raven.modal.Toast;
import static com.spk.utils.AlertUtils.getOptionAlert;
import com.spk.utils.AppResources;
import com.spk.utils.TabelUtils;
import com.spk.service.HasilSAWService;


public class FormHasilSAW extends Form {

    private final AlternatifService servisAlternatif = new AlternatifDAO();
    private final KriteriaService servisKriteria = new KriteriaDAO();
    private final NilaiService servisNilai = new NilaiDAO();
    private final HasilSAWService servisHasilSAW = new HasilSAWDAO();
    
    private JTable tblNormalisasi;
    private JTable tblPreferensi;
    private JTable tblRanking;

    private JButton btnSave;
    
    private List<HasilSAW> listHasil;
    private List<RankingSAW> listRanking;
    
    public FormHasilSAW() {
        init();
    }

    @Override
    public void formOpen() {
        super.formOpen();
        removeAll();
        init();
        revalidate();
        repaint();
    }
    
    private void init(){
        setLayout(new MigLayout("fillx, wrap", "[fill]", "[][][][]"));

        listHasil = hitungHasilSAW();
        listRanking = hitungRankingSAW(listHasil);
        
        add(setButton());
        JPanel panelSeparator = new JPanel(new MigLayout());
        panelSeparator.putClientProperty(FlatClientProperties.STYLE, "background:rgb(206,206,206)");
        add(panelSeparator, "growx, h 1px!");
        
        add(createTitle("Tabel Normalisasi"));
        add(initTableNormalisasi(), "growx");

        add(createTitle("Tabel Preferensi (Normalisasi x Bobot Normalisasi)"),"gapy 20");
        add(initTablePreferensi(), "growx");

        add(createTitle("Tabel Hasil Akhir & Ranking"));
        add(initTableRanking(), "growx");

        setTableProperties();
    }
    
    private JPanel setButton() {
        JPanel panel = new JPanel(new MigLayout("wrap, insets 0", "[][][]"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10");

        btnSave = new JButton("Save");
        btnSave.putClientProperty(
                FlatClientProperties.STYLE,
                "background:@accentColor;foreground:rgb(255,255,255)");

        btnSave.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "save_white.svg", 0.8f));
        btnSave.setIconTextGap(5);

        btnSave.addActionListener(e -> {

            servisHasilSAW.deleteHasil();
            servisHasilSAW.insertHasil(listHasil);

            servisHasilSAW.deleteRanking();
            servisHasilSAW.insertRanking(listRanking);

            Toast.show(
                    this,
                    Toast.Type.SUCCESS,
                    "Hasil perhitungan SAW berhasil disimpan",
                    getOptionAlert());
        });

        panel.add(btnSave, "hmin 30,wmin 50");

        return panel;
    }
    
    private JLabel createTitle(String text) {
        JLabel label = new JLabel(text);
        label.putClientProperty(FlatClientProperties.STYLE, "font:bold 16");
        return label;
    }
    
    private JPanel initTableNormalisasi() {
        JPanel panel = new JPanel(new MigLayout("fill, wrap, insets 10", "[fill]", "[]10[]"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        List<Kriteria> kriteriaList = servisKriteria.getData(Integer.MAX_VALUE, 1);
        List<Alternatif> alternatifList = servisAlternatif.getData(Integer.MAX_VALUE, 1);

        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("Alternatif");

        for (Kriteria k : kriteriaList) {
            model.addColumn(k.getNamaKriteria());
        }

        // 1. Tambahkan data alternatif
        for (Alternatif alternatif : alternatifList) {
            Object[] row = new Object[kriteriaList.size() + 1];
            row[0] = alternatif.getNamaPelanggan();

            for (int i = 0; i < kriteriaList.size(); i++) {
                Kriteria kriteria = kriteriaList.get(i);
                double normalisasi = listHasil.stream()
                        .filter(h -> h.getAlternatif().getIdAlternatif() == alternatif.getIdAlternatif()
                        && h.getKriteria().getIdKriteria() == kriteria.getIdKriteria())
                        .mapToDouble(HasilSAW::getNilaiNormalisasi)
                        .findFirst()
                        .orElse(0.0);
                row[i + 1] = String.format("%.4f", normalisasi);
            }
            model.addRow(row);
        }

        tblNormalisasi = new JTable(model);

        JScrollPane scroll = new JScrollPane(tblNormalisasi);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scroll, "growx");

        return panel;
    }
    
    private JPanel initTablePreferensi() {
        JPanel panel = new JPanel(new MigLayout("fill, wrap, insets 10", "[fill]", "[]10[]"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        List<Kriteria> kriteriaList = servisKriteria.getData(Integer.MAX_VALUE, 1);
        double totalBobot = kriteriaList.stream().mapToDouble(Kriteria::getBobot).sum();

        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("Alternatif");
        for (Kriteria k : kriteriaList) model.addColumn(k.getNamaKriteria());

        for (Alternatif alternatif : servisAlternatif.getData(Integer.MAX_VALUE, 1)) {
            Object[] row = new Object[kriteriaList.size() + 1];
            row[0] = alternatif.getNamaPelanggan();

            for (int i = 0; i < kriteriaList.size(); i++) {
                Kriteria k = kriteriaList.get(i);
                HasilSAW hasil = listHasil.stream()
                        .filter(h -> h.getAlternatif().getIdAlternatif() == alternatif.getIdAlternatif() 
                                && h.getKriteria().getIdKriteria() == k.getIdKriteria())
                        .findFirst().orElse(null);

                if (hasil != null) {
                    // Tampilkan rumus: Normalisasi x Bobot Normalisasi (Desimal)
                    row[i + 1] = String.format("%.4f × %.4f = %.4f", 
                                              hasil.getNilaiNormalisasi(), 
                                              (k.getBobot() / totalBobot), 
                                              hasil.getNilaiPreferensi());
                } else row[i + 1] = "-";
            }
            model.addRow(row);
        }

        // Baris Bobot Asli di bawah
        Object[] rowBobot = new Object[kriteriaList.size() + 1];
        rowBobot[0] = "Bobot (%)";
        for (int i = 0; i < kriteriaList.size(); i++) {
            double b = kriteriaList.get(i).getBobot();
            rowBobot[i + 1] = (b % 1 == 0) ? String.format("%.0f", b) : String.format("%.2f", b);
        }
        model.addRow(rowBobot);

        tblPreferensi = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {

                Component c = super.prepareRenderer(renderer, row, column);

                if (row == getRowCount() - 1) {
                    c.setBackground(new Color(230, 230, 230));
                    c.setFont(c.getFont().deriveFont(Font.BOLD));
                } else {
                    c.setBackground(getBackground());
                }

                return c;
            }
        };

        JScrollPane scroll = new JScrollPane(tblPreferensi);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        panel.add(scroll, "growx");

        return panel;
    }
    
    private JPanel initTableRanking() {

        JPanel panel = new JPanel(new MigLayout("fill, wrap, insets 10", "[fill]", "[]10[]"));
        panel.putClientProperty(FlatClientProperties.STYLE,
                "arc:10;background:rgb(255,255,255)");

        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("Alternatif");
        model.addColumn("Nilai Preferensi");
        model.addColumn("Ranking");

        for (RankingSAW ranking : listRanking) {

            model.addRow(new Object[]{
                ranking.getAlternatif().getNamaPelanggan(),
                String.format("%.4f", ranking.getNilaiPreferensi()),
                ranking.getRanking()
            });

        }
        
        tblRanking = new JTable(model);

        JScrollPane scroll = new JScrollPane(tblRanking);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        panel.add(scroll, "growx");

        return panel;
    }
    
    private List<HasilSAW> hitungHasilSAW() {
        List<Alternatif> alternatifList = servisAlternatif.getData(Integer.MAX_VALUE, 1);
        List<Kriteria> kriteriaList = servisKriteria.getData(Integer.MAX_VALUE, 1);
        List<HasilSAW> listHasil = new ArrayList<>();

        // Hitung total bobot untuk normalisasi agar perhitungan konsisten
        double totalBobot = kriteriaList.stream().mapToDouble(Kriteria::getBobot).sum();

        for (Alternatif alt : alternatifList) {
            List<Nilai> nilaiList = servisNilai.getNilaiByAlternatif(alt.getIdAlternatif());
            if (nilaiList.size() < kriteriaList.size()) continue;

            for (Kriteria kriteria : kriteriaList) {
                double nilaiAwal = getNilaiAwal(nilaiList, kriteria.getIdKriteria());
                double normalisasi = getNormalisasi(nilaiAwal, getMax(alternatifList, kriteria.getIdKriteria()), getMin(alternatifList, kriteria.getIdKriteria()), kriteria.getSifat());

                // Gunakan bobot ternormalisasi (Bobot / Total)
                double bobotNormalisasi = kriteria.getBobot() / totalBobot;
                double preferensi = normalisasi * bobotNormalisasi;

                HasilSAW hasil = new HasilSAW();
                hasil.setAlternatif(alt);
                hasil.setKriteria(kriteria);
                hasil.setNilaiNormalisasi(normalisasi);
                hasil.setNilaiPreferensi(preferensi);
                listHasil.add(hasil);
            }
        }
        return listHasil;
    }
    
    private List<RankingSAW> hitungRankingSAW(List<HasilSAW> listHasil) {

        List<RankingSAW> listRanking = new ArrayList<>();

        List<Alternatif> alternatifList =
                servisAlternatif.getData(Integer.MAX_VALUE, 1);

        for (Alternatif alternatif : alternatifList) {

            double total = listHasil.stream()
                    .filter(h -> h.getAlternatif().getIdAlternatif()
                            == alternatif.getIdAlternatif())
                    .mapToDouble(HasilSAW::getNilaiPreferensi)
                    .sum();

            RankingSAW ranking = new RankingSAW();
            ranking.setAlternatif(alternatif);
            ranking.setNilaiPreferensi(total);
            ranking.setTingkatKepuasan(tentukanKepuasan(total));

            listRanking.add(ranking);
        }

        listRanking.sort((r1, r2) ->
                Double.compare(r2.getNilaiPreferensi(), r1.getNilaiPreferensi()));

        for (int i = 0; i < listRanking.size(); i++) {
            listRanking.get(i).setRanking(i + 1);
        }

        return listRanking;
    }
    
    private String tentukanKepuasan(double skor) {
        if (skor >= 0.8) return "Sangat Puas";
        if (skor >= 0.6) return "Puas";
        if (skor >= 0.4) return "Cukup Puas";
        return "Kurang Puas";
    }
    
    private double getNilaiAwal(List<Nilai> nilaiList, int idKriteria) {

        return nilaiList.stream()
                .filter(n -> n.getKriteria().getIdKriteria() == idKriteria)
                .mapToDouble(n -> n.getSubKriteria().getNilai())
                .findFirst()
                .orElse(0.0);
    }
    
    private double getMax(List<Alternatif> alternatifList, int idKriteria) {

        return alternatifList.stream()
                .mapToDouble(a -> getNilaiAwal(
                        servisNilai.getNilaiByAlternatif(a.getIdAlternatif()),
                        idKriteria))
                .max()
                .orElse(0.0);
    }
    
    private double getMin(List<Alternatif> alternatifList, int idKriteria) {

        return alternatifList.stream()
                .mapToDouble(a -> getNilaiAwal(
                        servisNilai.getNilaiByAlternatif(a.getIdAlternatif()),
                        idKriteria))
                .min()
                .orElse(0.0);
    }
    
    private double getNormalisasi(double nilaiAwal, double max, double min, String sifat) {
        if (nilaiAwal == 0) return 0; // Mencegah pembagian dengan nol

        if ("Benefit".equalsIgnoreCase(sifat)) {
            // Benefit: Nilai tinggi lebih baik
            return max == 0 ? 0 : nilaiAwal / max;
        } else {
            // Cost: Nilai rendah lebih baik (Rumus: Min / Nilai)
            return min / nilaiAwal;
        }
    }
    
    private void setTableProperties(){
        TabelUtils.setColumnWidths(tblNormalisasi, new int[]{0}, new int[]{250});
        TabelUtils.setHeaderAlignment(tblNormalisasi, new int[]{0}, new int[]{JLabel.LEFT}, JLabel.LEFT);
        
        tblNormalisasi.putClientProperty(FlatClientProperties.STYLE, "" +
                 "showHorizontalLines:true;" +
                 "intercellSpacing:0,1");
        
        TabelUtils.setColumnWidths(tblPreferensi, new int[]{0}, new int[]{250});
        TabelUtils.setHeaderAlignment(tblPreferensi, new int[]{0}, new int[]{JLabel.LEFT}, JLabel.LEFT);
        tblPreferensi.putClientProperty(FlatClientProperties.STYLE, "" +
                 "showHorizontalLines:true;" +
                 "intercellSpacing:0,1");
        
        TabelUtils.setColumnWidths(tblRanking, new int[]{0}, new int[]{250});
        TabelUtils.setHeaderAlignment(tblRanking, new int[]{0}, new int[]{JLabel.LEFT}, JLabel.LEFT);
        tblRanking.putClientProperty(FlatClientProperties.STYLE, "" +
                 "showHorizontalLines:true;" +
                 "intercellSpacing:0,1");
    }

}

