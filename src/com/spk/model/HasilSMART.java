package com.spk.model;

/**
 *
 * @author Kidou Code
 */
public class HasilSMART {

    private int id;
    private Alternatif alternatif;
    private Kriteria kriteria;

    private double nilaiAwal;
    private double nilaiUtility;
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

    public double getNilaiUtility() {
        return nilaiUtility;
    }

    public void setNilaiUtility(double nilaiUtility) {
        this.nilaiUtility = nilaiUtility;
    }

    public double getNilaiPreferensi() {
        return nilaiPreferensi;
    }

    public void setNilaiPreferensi(double nilaiPreferensi) {
        this.nilaiPreferensi = nilaiPreferensi;
    }
}
