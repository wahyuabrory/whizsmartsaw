package com.spk.form;

import com.formdev.flatlaf.FlatClientProperties;
import com.spk.dao.AlternatifDAO;
import com.spk.dao.KriteriaDAO;
import com.spk.dao.NilaiDAO;
import com.spk.main.Form;
import com.spk.model.Alternatif;
import com.spk.model.Kriteria;
import com.spk.model.Nilai;
import com.spk.service.AlternatifService;
import com.spk.service.KriteriaService;
import com.spk.service.NilaiService;
import com.spk.utils.TabelUtils;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import net.miginfocom.swing.MigLayout;

public class FormPerhitunganSAW extends Form {

    private final AlternatifService servisAlternatif = new AlternatifDAO();
    private final KriteriaService servisKriteria = new KriteriaDAO();
    private final NilaiService servisNilai = new NilaiDAO();

    private JTable tblNilai, tblRumus, tblBobot;

    public FormPerhitunganSAW() {
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap", "[fill]", "[][fill][][fill][][fill]"));
        
        add(createTitle("Tabel Nilai Alternatif + Max/Min"));
        add(initTableNilai(), "growx");

        add(createTitle("Tabel Normalisasi Bobot"));
        add(initTableBobotNormalisasi(), "growx");
        
        add(createTitle("Tabel Rumus Normalisasi"));
        add(initTableRumus(), "growx");

        setTableProperties();
    }

    private JLabel createTitle(String text) {
        JLabel label = new JLabel(text);
        label.putClientProperty(FlatClientProperties.STYLE, "font:bold 16");
        return label;
    }

    private JPanel initTableNilai() {
        JPanel panel = createPanel();
        List<Alternatif> altList = servisAlternatif.getData(Integer.MAX_VALUE, 1);
        List<Kriteria> kritList = servisKriteria.getData(Integer.MAX_VALUE, 1);

        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("Alternatif");
        for (Kriteria k : kritList) model.addColumn(k.getNamaKriteria());

        for (Alternatif alt : altList) {
            List<Nilai> nilaiList = servisNilai.getNilaiByAlternatif(alt.getIdAlternatif());
            Object[] row = new Object[kritList.size() + 1];
            row[0] = alt.getNamaPelanggan();
            for (int i = 0; i < kritList.size(); i++) {
                final int idK = kritList.get(i).getIdKriteria();
                row[i+1] = formatNumber(nilaiList.stream().filter(n -> n.getKriteria().getIdKriteria() == idK).mapToDouble(n -> n.getSubKriteria().getNilai()).findFirst().orElse(0.0));
            }
            model.addRow(row);
        }

        // Baris Max & Min
        Object[] rowMax = new Object[kritList.size() + 1]; rowMax[0] = "Nilai Max";
        Object[] rowMin = new Object[kritList.size() + 1]; rowMin[0] = "Nilai Min";
        for (int i = 0; i < kritList.size(); i++) {
            final int idK = kritList.get(i).getIdKriteria();
            rowMax[i+1] = formatNumber(altList.stream().mapToDouble(a -> getNilai(a.getIdAlternatif(), idK)).max().orElse(0.0));
            rowMin[i+1] = formatNumber(altList.stream().mapToDouble(a -> getNilai(a.getIdAlternatif(), idK)).min().orElse(0.0));
        }
        model.addRow(rowMax); model.addRow(rowMin);

        tblNilai = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                if (row >= getRowCount() - 2) { c.setBackground(new Color(230, 230, 230)); c.setFont(c.getFont().deriveFont(Font.BOLD)); }
                else c.setBackground(getBackground());
                return c;
            }
        };
        
        JScrollPane scroll = new JScrollPane(tblNilai);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        panel.add(scroll, "growx");
        
        return panel;
    }

    private JPanel initTableBobotNormalisasi() {
        JPanel panel = createPanel();
        List<Kriteria> kritList = servisKriteria.getData(Integer.MAX_VALUE, 1);
        
        double totalBobot = kritList.stream().mapToDouble(Kriteria::getBobot).sum();

        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("Kriteria");
        model.addColumn("Bobot (%)");
        model.addColumn("Bobot Normalisasi (W)");

        for (Kriteria k : kritList) {
            model.addRow(new Object[]{
                k.getNamaKriteria(),
                formatNumber(k.getBobot()),
                String.format("%.4f", (k.getBobot() / totalBobot))
            });
        }
        tblBobot = new JTable(model);
        JScrollPane scroll = new JScrollPane(tblBobot);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scroll, "growx");
        return panel;
    }
    
    private JPanel initTableRumus() {
        JPanel panel = createPanel();
        List<Alternatif> altList = servisAlternatif.getData(Integer.MAX_VALUE, 1);
        List<Kriteria> kritList = servisKriteria.getData(Integer.MAX_VALUE, 1);

        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("Alternatif");
        for (Kriteria k : kritList) model.addColumn(k.getNamaKriteria());

        for (Alternatif alt : altList) {
            Object[] row = new Object[kritList.size() + 1];
            row[0] = alt.getNamaPelanggan();
            for (int i = 0; i < kritList.size(); i++) {
                Kriteria k = kritList.get(i);
                double val = getNilai(alt.getIdAlternatif(), k.getIdKriteria());
                double max = altList.stream().mapToDouble(a -> getNilai(a.getIdAlternatif(), k.getIdKriteria())).max().orElse(0.0);
                double min = altList.stream().mapToDouble(a -> getNilai(a.getIdAlternatif(), k.getIdKriteria())).min().orElse(0.0);
                row[i + 1] = k.getSifat().equalsIgnoreCase("Benefit") ? formatNumber(val) + "/" + formatNumber(max) : formatNumber(min) + "/" + formatNumber(val);
            }
            model.addRow(row);
        }
        tblRumus = new JTable(model);
        
        JScrollPane scroll = new JScrollPane(tblRumus);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        panel.add(scroll, "growx");
        return panel;
    }

    private double getNilai(int idAlt, int idKrit) {
        return servisNilai.getNilaiByAlternatif(idAlt).stream()
                .filter(n -> n.getKriteria().getIdKriteria() == idKrit)
                .mapToDouble(n -> n.getSubKriteria().getNilai()).findFirst().orElse(0.0);
    }

    private String formatNumber(double n) {
        return (n % 1 == 0) ? String.valueOf((int) n) : String.format("%.2f", n);
    }

    private JPanel createPanel() {
        JPanel p = new JPanel(new MigLayout("fill, wrap, insets 10", "[fill]", "[]"));
        p.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");
        return p;
    }

    private void setTableProperties(){
        TabelUtils.setColumnWidths(tblNilai, new int[]{0}, new int[]{250});
        TabelUtils.setHeaderAlignment(tblNilai, new int[]{0}, new int[]{JLabel.LEFT}, JLabel.LEFT);
        tblNilai.putClientProperty(FlatClientProperties.STYLE, "" +
                 "showHorizontalLines:true;" +
                 "intercellSpacing:0,1");
        
        TabelUtils.setColumnWidths(tblBobot, new int[]{0}, new int[]{250});
        TabelUtils.setHeaderAlignment(tblBobot, new int[]{0}, new int[]{JLabel.LEFT}, JLabel.LEFT);
        tblBobot.putClientProperty(FlatClientProperties.STYLE, "" +
                 "showHorizontalLines:true;" +
                 "intercellSpacing:0,1");
        
        TabelUtils.setColumnWidths(tblRumus, new int[]{0}, new int[]{250});
        TabelUtils.setHeaderAlignment(tblRumus, new int[]{0}, new int[]{JLabel.LEFT}, JLabel.LEFT);
        tblRumus.putClientProperty(FlatClientProperties.STYLE, "" +
                 "showHorizontalLines:true;" +
                 "intercellSpacing:0,1");
    }
}