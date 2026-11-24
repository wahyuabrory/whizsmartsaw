package com.spk.service;

import com.spk.model.SubKriteria;
import java.util.List;

public interface SubKriteriaService {

    void insertData(SubKriteria model);
    void updateData(SubKriteria model);
    void deleteData(int idSubKriteria);
    void resetAutoIncrement();
    
    List<SubKriteria> getByKriteria(int idKriteria);
    List<SubKriteria> getData(int itemsPerPage, int currentPage);
    List<SubKriteria> searchData(String keyword, int itemsPerPage, int currentPage);
    
    boolean validasiNamaSubKriteria(SubKriteria model);
    
    int getTotalItems(String keyword);
}
