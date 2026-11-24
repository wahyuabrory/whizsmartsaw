package com.spk.service;

import com.spk.model.HasilSAW;
import com.spk.model.RankingSAW;
import com.spk.model.Report;
import java.util.List;

public interface HasilSAWService {

    void deleteHasil();
    void insertHasil(List<HasilSAW> list);

    void deleteRanking();
    void insertRanking(List<RankingSAW> list);
    
    List<Report> getDataHasilSAW(int itemsPerPage, int currentPage);
    List<Report> searchDataHasilSAW(String keyword, int itemsPerPage, int currentPage);
    int getTotalItemsHasilSAW(String keyword);
}
