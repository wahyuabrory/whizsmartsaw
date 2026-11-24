package com.spk.model;

/**
 *
 * @author Kidou Code
 */
public class RankingSMART {

    private int id;
    private Alternatif alternatif;

    private double nilaiPreferensi;
    private int ranking;
    private String tingkatKepuasan;

    public String getTingkatKepuasan() {
        return tingkatKepuasan;
    }

    public void setTingkatKepuasan(String tingkatKepuasan) {
        this.tingkatKepuasan = tingkatKepuasan;
    }
    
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

    public double getNilaiPreferensi() {
        return nilaiPreferensi;
    }

    public void setNilaiPreferensi(double nilaiPreferensi) {
        this.nilaiPreferensi = nilaiPreferensi;
    }

    public int getRanking() {
        return ranking;
    }

    public void setRanking(int ranking) {
        this.ranking = ranking;
    }
}
