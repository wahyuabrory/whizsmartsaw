package com.spk.model;

/**
 *
 * @author Kidou Code
 */
public class Alternatif {

    private int idAlternatif;
    private String kodeAlternatif;
    private String namaPelanggan;
    private String kontak;
    private String alamat;

    public Alternatif() {
    }

    public Alternatif(int idAlternatif, String namaPelanggan) {
        this.idAlternatif = idAlternatif;
        this.namaPelanggan = namaPelanggan;
    }
    
    public int getIdAlternatif() {
        return idAlternatif;
    }

    public void setIdAlternatif(int idAlternatif) {
        this.idAlternatif = idAlternatif;
    }

    public String getKodeAlternatif() {
        return kodeAlternatif;
    }

    public void setKodeAlternatif(String kodeAlternatif) {
        this.kodeAlternatif = kodeAlternatif;
    }

    public String getNamaPelanggan() {
        return namaPelanggan;
    }

    public void setNamaPelanggan(String namaPelanggan) {
        this.namaPelanggan = namaPelanggan;
    }

    public String getKontak() {
        return kontak;
    }

    public void setKontak(String kontak) {
        this.kontak = kontak;
    }

    public String getAlamat() {
        return alamat;
    }

    public void setAlamat(String alamat) {
        this.alamat = alamat;
    }

    
    
    @Override
    public String toString() {
        return namaPelanggan;
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }

        Alternatif other = (Alternatif) obj;

        return idAlternatif == other.idAlternatif;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(idAlternatif);
    }
}
