package com.spk.service;

import com.spk.model.Alternatif;
import java.util.List;

public interface AlternatifService {

    void insertData(Alternatif model);
    void updateData(Alternatif model);
    void deleteData(int idAlternatif);
    void resetAutoIncrement();
    
    List<Alternatif> getData(int itemsPerPage, int currentPage);
    List<Alternatif> searchData(String keyword, int itemsPerPage, int currentPage);
    
    String generateKodeAlternatif();
    
    int getTotalItems(String keyword);
}
