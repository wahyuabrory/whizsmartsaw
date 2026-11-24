package com.spk.service;

import com.spk.model.Ranking;
import java.util.List;

public interface RankingService {
    
    List<Ranking> getDataRanking(int itemsPerPage, int currentPage);
    List<Ranking> searchDataRanking(String keyword, int itemsPerPage, int currentPage);
    int getTotalItemsRanking(String keyword);
}
