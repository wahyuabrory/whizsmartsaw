package com.spk.model;

/**
 *
 * @author Kidou Code
 */
public class Nilai {

    private int idNilai;
    private Alternatif alternatif;
    private Kriteria kriteria;
    private SubKriteria subKriteria;

    public Nilai() {
    }

    public Nilai(int idNilai, Alternatif alternatif, Kriteria kriteria, SubKriteria subKriteria) {
        this.idNilai = idNilai;
        this.alternatif = alternatif;
        this.kriteria = kriteria;
        this.subKriteria = subKriteria;
    }
    
    public int getIdNilai() {
        return idNilai;
    }

    public void setIdNilai(int idNilai) {
        this.idNilai = idNilai;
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

    public SubKriteria getSubKriteria() {
        return subKriteria;
    }

    public void setSubKriteria(SubKriteria subKriteria) {
        this.subKriteria = subKriteria;
    }
}
