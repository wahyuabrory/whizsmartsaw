package com.spk.service;

public interface ReportService {
    void previewKriteria();
    void exportKriteriaPDF();
    void exportKriteriaExcel();
    
    void previewSubKriteria();
    void exportSubKriteriaPDF();
    void exportSubKriteriaExcel();
    
    void previewAlternatif();
    void exportAlternatifPDF();
    void exportAlternatifExcel();
    
    void previewNilaiAlternatif();
    void exportNilaiAlternatifPDF();
    void exportNilaiAlternatifExcel();
    
    void previewHasilSAW();
    void exportHasilSAWPDF();
    void exportHasilSAWExcel();
    
    void previewHasilSMART();
    void exportHasilSMARTPDF();
    void exportHasilSMARTExcel();
    
    void previewRanking();
    void exportRankingPDF();
    void exportRankingExcel();
}
