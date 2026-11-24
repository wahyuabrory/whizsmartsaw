package com.spk.model;

/**
 *
 * @author Kidou Code
 */
public class HasilSAW {

    private int id;
    private Alternatif alternatif;
    private Kriteria kriteria;

    private double nilaiAwal;
    private double nilaiNormalisasi;
    private double nilaiPreferensi;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Alternatif getAlternatif() {
        return alternatif;
    }

    public void setAlternatif(Alternatif alternatif) {
        this.alternatif = alternatif;
    }

    public Kriteria getKriteria() {
        return kriteria;
    }

    public void setKriteria(Kriteria kriteria) {
        this.kriteria = kriteria;
    }

    public double getNilaiAwal() {
        return nilaiAwal;
    }

    public void setNilaiAwal(double nilaiAwal) {
        this.nilaiAwal = nilaiAwal;
    }

    public double getNilaiNormalisasi() {
        return nilaiNormalisasi;
    }

    public void setNilaiNormalisasi(double nilaiNormalisasi) {
        this.nilaiNormalisasi = nilaiNormalisasi;
    }

    public double getNilaiPreferensi() {
        return nilaiPreferensi;
    }

    public void setNilaiPreferensi(double nilaiPreferensi) {
        this.nilaiPreferensi = nilaiPreferensi;
    }
}
