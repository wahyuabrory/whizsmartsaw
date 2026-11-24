package com.spk.model;

/**
 *
 * @author Kidou Code
 */
public class Ranking {

    private String namaPelanggan;
    private double nilaiSAW;
    private int rankingSAW;
    private double nilaiSMART;
    private int rankingSMART;
    private int selisih;

    private String kepuasanSAW;
    private String kepuasanSMART;

    public String getKepuasanSAW() {
        return kepuasanSAW;
    }

    public void setKepuasanSAW(String kepuasanSAW) {
        this.kepuasanSAW = kepuasanSAW;
    }

    public String getKepuasanSMART() {
        return kepuasanSMART;
    }

    public void setKepuasanSMART(String kepuasanSMART) {
        this.kepuasanSMART = kepuasanSMART;
    }
    
    public String getNamaPelanggan() {
        return namaPelanggan;
    }

    public void setNamaPelanggan(String namaPelanggan) {
        this.namaPelanggan = namaPelanggan;
    }

    public double getNilaiSAW() {
        return nilaiSAW;
    }

    public void setNilaiSAW(double nilaiSAW) {
        this.nilaiSAW = nilaiSAW;
    }

    public int getRankingSAW() {
        return rankingSAW;
    }

    public void setRankingSAW(int rankingSAW) {
        this.rankingSAW = rankingSAW;
    }

    public double getNilaiSMART() {
        return nilaiSMART;
    }

    public void setNilaiSMART(double nilaiSMART) {
        this.nilaiSMART = nilaiSMART;
    }

    public int getRankingSMART() {
        return rankingSMART;
    }

    public void setRankingSMART(int rankingSMART) {
        this.rankingSMART = rankingSMART;
    }

    public int getSelisih() {
        return selisih;
    }

    public void setSelisih(int selisih) {
        this.selisih = selisih;
    }
    
    
}
