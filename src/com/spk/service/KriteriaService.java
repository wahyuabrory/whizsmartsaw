package com.spk.service;

import com.spk.model.Kriteria;
import java.util.List;

public interface KriteriaService {

    void insertData(Kriteria model);
    void updateData(Kriteria model);
    void deleteData(int idKriteria);
    void resetAutoIncrement();
    
    List<Kriteria> getData(int itemsPerPage, int currentPage);
    List<Kriteria> searchData(String keyword, int itemsPerPage, int currentPage);
    
    String generateKodeKriteria();
    boolean validasiNamaKriteria(Kriteria model);
    
    int getTotalItems(String keyword);
}
