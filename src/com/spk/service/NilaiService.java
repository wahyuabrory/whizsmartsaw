package com.spk.service;

import com.spk.model.Nilai;
import java.util.List;

public interface NilaiService {

    boolean isNilaiExist(int idAlternatif);
    void insertBatch(List<Nilai> nilaiList);
    void updateBatch(List<Nilai> nilaiList);
    void deleteByAlternatif(int idAlternatif);

    List<Nilai> getNilaiByAlternatif(int idAlternatif);
    List<Integer> getAlternatifWithNilai();
}
