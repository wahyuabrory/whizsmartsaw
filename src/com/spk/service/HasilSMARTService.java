package com.spk.service;

import com.spk.model.HasilSMART;
import com.spk.model.RankingSMART;
import com.spk.model.Report;
import java.util.List;

public interface HasilSMARTService {

    void deleteHasil();
    void insertHasil(List<HasilSMART> list);

    void deleteRanking();
    void insertRanking(List<RankingSMART> list);
    
    List<Report> getDataHasilSMART(int itemsPerPage, int currentPage);
    List<Report> searchDataHasilSMART(String keyword, int itemsPerPage, int currentPage);
    int getTotalItemsHasilSMART(String keyword);
}
