package com.spk.model;

/**
 *
 * @author Kidou Code
 */
public class SubKriteria {

    private int idSubKriteria;
    private Kriteria kriteria;
    private String namaSubKriteria;
    private double nilai;    

    public SubKriteria() {
    }

    public SubKriteria(int idSubKriteria, String namaSubKriteria) {
        this.idSubKriteria = idSubKriteria;
        this.namaSubKriteria = namaSubKriteria;
    }
    
    public int getIdSubKriteria() {
        return idSubKriteria;
    }

    public void setIdSubKriteria(int idSubKriteria) {
        this.idSubKriteria = idSubKriteria;
    }

    public Kriteria getKriteria() {
        return kriteria;
    }

    public void setKriteria(Kriteria kriteria) {
        this.kriteria = kriteria;
    }

    public String getNamaSubKriteria() {
        return namaSubKriteria;
    }

    public void setNamaSubKriteria(String namaSubKriteria) {
        this.namaSubKriteria = namaSubKriteria;
    }

    public double getNilai() {
        return nilai;
    }

    public void setNilai(double nilai) {
        this.nilai = nilai;
    }
    
    @Override
    public String toString() {
        return namaSubKriteria;
    }
}
