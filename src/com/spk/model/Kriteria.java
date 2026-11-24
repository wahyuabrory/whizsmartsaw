package com.spk.model;

/**
 *
 * @author Kidou Code
 */
public class Kriteria {

    private int idKriteria;
    private String kodeKriteria;
    private String namaKriteria;
    private double bobot;
    private String sifat;

    public Kriteria() {
    }

    public Kriteria(int idKriteria, String namaKriteria) {
        this.idKriteria = idKriteria;
        this.namaKriteria = namaKriteria;
    }
    
    public int getIdKriteria() {
        return idKriteria;
    }

    public void setIdKriteria(int idKriteria) {
        this.idKriteria = idKriteria;
    }

    public String getKodeKriteria() {
        return kodeKriteria;
    }

    public void setKodeKriteria(String kodeKriteria) {
        this.kodeKriteria = kodeKriteria;
    }

    public String getNamaKriteria() {
        return namaKriteria;
    }

    public void setNamaKriteria(String namaKriteria) {
        this.namaKriteria = namaKriteria;
    }

    public double getBobot() {
        return bobot;
    }

    public void setBobot(double bobot) {
        this.bobot = bobot;
    }

    public String getSifat() {
        return sifat;
    }

    public void setSifat(String sifat) {
        this.sifat = sifat;
    }
    
    @Override
    public String toString() {
        return (namaKriteria == null) ? "Pilih Kriteria" : namaKriteria;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Kriteria other = (Kriteria) obj;
        return idKriteria == other.idKriteria;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(idKriteria);
    }
}
