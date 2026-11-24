package com.spk.service;

import com.spk.model.Report;
import java.util.List;

public interface NilaiAlternatifService {
    
    List<Report> getData(int itemsPerPage, int currentPage);
    List<Report> searchData(String keyword, int itemsPerPage, int currentPage);
    int getTotalItems(String keyword);
}
