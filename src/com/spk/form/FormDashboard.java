package com.spk.form;

import com.formdev.flatlaf.FlatClientProperties;
import com.spk.main.Form;
import java.awt.Insets;
import javax.swing.*;
import net.miginfocom.swing.MigLayout;

public class FormDashboard extends Form {

    public FormDashboard() {
        init();
    }

    private void init() {

        setLayout(new MigLayout("fill, insets 0"));

        JPanel content = new JPanel(new MigLayout(
                "fillx, insets 10, wrap",
                "[grow,fill]",
                "[]10[]10[]"));

        content.setOpaque(false);

        content.add(panelTitle(), "growx");
        content.add(panelDetail(), "growx");
        content.add(panelRumus(), "growx");

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        scroll.getVerticalScrollBar().setUnitIncrement(16);

        add(scroll, "grow");
        
        SwingUtilities.invokeLater(() -> {
            scroll.getVerticalScrollBar().setValue(0);
        });
    }

    private JPanel panelTitle() {
        JPanel panel = new JPanel(new MigLayout(
        "fillx, insets 20",
        "[grow,fill]",
        "[]"));
        panel.putClientProperty(FlatClientProperties.STYLE,
                "arc:10;background:rgb(255,255,255)");

        JTextArea lbTitle = new JTextArea();

        lbTitle.setText(
                "Sistem Pendukung Keputusan Penilaian Tingkat Pelayanan dan Kepuasan "
                + "Pelanggan Hotel Menggunakan Metode Simple Additive Weighting (SAW) "
                + "dan Simple Multi Attribute Rating Technique (SMART)");

        lbTitle.setEditable(false);
        lbTitle.setOpaque(false);
        lbTitle.setLineWrap(true);
        lbTitle.setWrapStyleWord(true);
        lbTitle.setBorder(null);

        lbTitle.putClientProperty(
                FlatClientProperties.STYLE,
                "font:bold +3;foreground:@accentColor");

        panel.add(lbTitle, "growx, pushx");

        return panel;
    }

    private JPanel panelDetail() {

        JPanel panel = new JPanel(new MigLayout(
                "fill, insets 20",
                "fill",
                "[]10[]10[]10[]"));

        panel.putClientProperty(FlatClientProperties.STYLE,
                "arc:10;background:rgb(255,255,255)");

        JLabel lbDef = new JLabel("Definisi Metode SAW dan SMART");
        lbDef.putClientProperty(FlatClientProperties.STYLE,
                "font:bold 14");
        panel.add(lbDef, "wrap");

        JTextArea textDefinisi = new JTextArea();

        textDefinisi.setText("Simple Additive Weighting (SAW) merupakan metode pengambilan keputusan "
                + "yang menggunakan proses normalisasi nilai kemudian menjumlahkan nilai "
                + "terbobot untuk memperoleh nilai preferensi setiap alternatif. "
                + "Sedangkan Simple Multi Attribute Rating Technique (SMART) merupakan "
                + "metode pengambilan keputusan yang menghitung nilai utilitas berdasarkan "
                + "bobot setiap kriteria sehingga menghasilkan nilai akhir untuk menentukan "
                + "peringkat alternatif. Dalam aplikasi ini, setiap kriteria memiliki sub "
                + "kriteria yang digunakan sebagai acuan pemberian nilai sehingga proses "
                + "penilaian menjadi lebih objektif, konsisten, dan terstruktur.");

        textDefinisi.setEditable(false);
        textDefinisi.setOpaque(false);
        textDefinisi.setLineWrap(true);
        textDefinisi.setWrapStyleWord(true);
        textDefinisi.setBorder(null);

        textDefinisi.putClientProperty(
                FlatClientProperties.STYLE,
                "font:14");
        
        textDefinisi.setEditable(false);
        textDefinisi.setOpaque(false);
        textDefinisi.setMargin(new Insets(0, 0, 0, 0));

        panel.add(textDefinisi, "wrap");

        JEditorPane lbCara = new JEditorPane();

        lbCara.setContentType("text/html");
        lbCara.setEditable(false);
        lbCara.setOpaque(false);
        lbCara.putClientProperty(
                FlatClientProperties.STYLE,
                "font:14");

        lbCara.setText("<html>"
                + "<b>Cara Penggunaan :</b><br><br>"

                + "1. Tambahkan data kriteria penilaian pelayanan dan kepuasan pelanggan.<br>"
                + "2. Tambahkan sub kriteria sebagai acuan pemberian nilai pada setiap kriteria.<br>"
                + "3. Tentukan bobot serta jenis atribut (Benefit atau Cost) pada setiap kriteria.<br>"
                + "4. Masukkan data alternatif beserta nilai berdasarkan sub kriteria yang dipilih.<br>"
                + "5. Jalankan proses perhitungan menggunakan metode SAW atau SMART.<br>"
                + "6. Lihat hasil peringkat untuk mengetahui alternatif terbaik serta membandingkan hasil kedua metode."
                + "</html>");

        panel.add(lbCara, "wrap");

        JTextArea lbTips = new JTextArea();

        lbTips.setText(
                "• Pastikan setiap kriteria telah memiliki sub kriteria yang sesuai.\n"
                + "• Gunakan bobot kriteria sesuai tingkat kepentingannya.\n"
                + "• Pilih sub kriteria yang tepat saat memberikan penilaian.\n"
                + "• Bandingkan hasil metode SAW dan SMART.");

        lbTips.setEditable(false);
        lbTips.setOpaque(false);
        lbTips.setLineWrap(true);
        lbTips.setWrapStyleWord(true);
        lbTips.setBorder(null);

        panel.add(lbTips, "wrap");

        return panel;
    }

    private JPanel panelRumus() {

        JPanel panel = new JPanel(new MigLayout(
                "fillx, insets 20, wrap",
                "[grow,fill][grow,fill]",
                "[]15[grow]"));

        panel.putClientProperty(FlatClientProperties.STYLE,
                "arc:10;background:rgb(255,255,255)");

        JLabel lbTitle = new JLabel("Rumus Perhitungan Metode SAW dan SMART");
        lbTitle.putClientProperty(FlatClientProperties.STYLE,
                "font:bold +1");

        panel.add(lbTitle, "span 2, center, wrap");

        //=========================================================
        // PANEL SAW
        //=========================================================
        JPanel panelSaw = new JPanel(new MigLayout(
                "fillx, wrap, insets 10",
                "[grow,fill]",
                "[]10[]10[]"));

        panelSaw.setOpaque(false);

        JLabel lbSaw = new JLabel("Metode SAW (Simple Additive Weighting)");
        lbSaw.putClientProperty(FlatClientProperties.STYLE,
                "font:bold 15;foreground:@accentColor");

        panelSaw.add(lbSaw, "wrap");

        JTextPane saw = new JTextPane();
        saw.setContentType("text/html");
        saw.setEditable(false);
        saw.setOpaque(false);

        saw.setText(
                "<html>"
                + "<b>1. Normalisasi Bobot</b><br>"
                + "<div style='margin-left:18px'>"
                + "<i>W<sub>j</sub> = w<sub>j</sub> / Σw<sub>j</sub></i>"
                + "</div><br>"

                + "<b>2. Normalisasi Matriks</b><br>"
                + "<div style='margin-left:18px'>"
                + "Jika atribut <b>Benefit</b> :<br>"
                + "<i>R<sub>ij</sub> = X<sub>ij</sub> / Max(X<sub>ij</sub>)</i><br><br>"

                + "Jika atribut <b>Cost</b> :<br>"
                + "<i>R<sub>ij</sub> = Min(X<sub>ij</sub>) / X<sub>ij</sub></i>"
                + "</div><br>"

                + "<b>3. Nilai Preferensi</b><br>"
                + "<div style='margin-left:18px'>"
                + "<i>V<sub>i</sub> = Σ(W<sub>j</sub> × R<sub>ij</sub>)</i>"
                + "</div>"
                + "</html>");

        panelSaw.add(saw, "growx");

        //=========================================================
        // PANEL SMART
        //=========================================================
        JPanel panelSmart = new JPanel(new MigLayout(
                "fillx, wrap, insets 10",
                "[grow,fill]",
                "[]10[]10[]"));

        panelSmart.setOpaque(false);

        JLabel lbSmart = new JLabel("Metode SMART (Simple Multi Attribute Rating Technique)");
        lbSmart.putClientProperty(FlatClientProperties.STYLE,
                "font:bold 15;foreground:@accentColor");

        panelSmart.add(lbSmart, "wrap");

        JTextPane smart = new JTextPane();
        smart.setContentType("text/html");
        smart.setEditable(false);
        smart.setOpaque(false);

        smart.setText(
                "<html>"
                + "<b>1. Normalisasi Bobot</b><br>"
                + "<div style='margin-left:18px'>"
                + "<i>W<sub>j</sub> = w<sub>j</sub> / Σw<sub>j</sub></i>"
                + "</div><br>"

                + "<b>2. Nilai Utility</b><br>"
                + "<div style='margin-left:18px'>"
                + "Jika atribut <b>Benefit</b> :<br>"
                + "<i>U<sub>ij</sub> = (X<sub>ij</sub> - X<sub>min</sub>) / "
                + "(X<sub>max</sub> - X<sub>min</sub>)</i><br><br>"

                + "Jika atribut <b>Cost</b> :<br>"
                + "<i>U<sub>ij</sub> = (X<sub>max</sub> - X<sub>ij</sub>) / "
                + "(X<sub>max</sub> - X<sub>min</sub>)</i>"
                + "</div><br>"

                + "<b>3. Nilai Akhir (Preferensi)</b><br>"
                + "<div style='margin-left:18px'>"
                + "<i>S<sub>i</sub> = Σ(W<sub>j</sub> × U<sub>ij</sub>)</i>"
                + "</div>"
                + "</html>");

        panelSmart.add(smart, "growx");

        panel.add(panelSaw, "grow");
        panel.add(panelSmart, "grow");

        return panel;
    }
}