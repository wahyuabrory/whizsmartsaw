package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.Kriteria;
import com.spk.service.KriteriaService;
import com.spk.service.ReportService;
import java.awt.Desktop;
import java.awt.Insets;
import java.io.File;
import java.sql.Connection;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import net.sf.jasperreports.view.JasperViewer;

public class ReportDAO implements ReportService{

    private final Connection conn;
    private final KriteriaService serviceKriteria = new KriteriaDAO();
    private List<Kriteria> listKriteria;
    
    public ReportDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
        this.listKriteria = serviceKriteria.getData(Integer.MAX_VALUE,1);
    }

    @Override
    public void previewKriteria() {
        preview("ReportKriteria",null);
    }

    @Override
    public void exportKriteriaPDF() {
        exportPDF("ReportKriteria", "Save Report Kriteria",null);
    }

    @Override
    public void exportKriteriaExcel() {
        exportExcel("ReportKriteria", "Save Report Kriteria",null);
    }
    
    @Override
    public void previewSubKriteria() {
        preview("ReportSubKriteria",null);
    }

    @Override
    public void exportSubKriteriaPDF() {
        exportPDF("ReportSubKriteria", "Save Report Sub Kriteria",null);
    }

    @Override
    public void exportSubKriteriaExcel() {
        exportExcel("ReportSubKriteria", "Save Report Sub Kriteria",null);
    }
    
    @Override
    public void previewAlternatif() {
        preview("ReportAlternatif",null);
    }

    @Override
    public void exportAlternatifPDF() {
        exportPDF("ReportAlternatif", "Save Report Alternatif",null);
    }

    @Override
    public void exportAlternatifExcel() {
        exportExcel("ReportAlternatif", "Save Report Alternatif",null);
    }
    
    @Override
    public void previewNilaiAlternatif() {
        preview("ReportNilaiAlternatif", getParameterKriteria());
    }

    @Override
    public void exportNilaiAlternatifPDF() {
        exportPDF("ReportNilaiAlternatif", "Save Report Nilai Alternatif",getParameterKriteria());
    }

    @Override
    public void exportNilaiAlternatifExcel() {
        exportExcel("ReportNilaiAlternatif", "Save Report Nilai Alternatif",getParameterKriteria());
    }
    
    @Override
    public void previewHasilSAW() {
        preview("ReportHasilSAW", getParameterKriteria());
    }

    @Override
    public void exportHasilSAWPDF() {
        exportPDF("ReportHasilSAW", "Save Report Hasil SAW",getParameterKriteria());
    }

    @Override
    public void exportHasilSAWExcel() {
        exportExcel("ReportHasilSAW", "Save Report Hasil SAW",getParameterKriteria());
    }
    
    @Override
    public void previewHasilSMART() {
        preview("ReportHasilSMART", getParameterKriteria());
    }

    @Override
    public void exportHasilSMARTPDF() {
        exportPDF("ReportHasilSMART", "Save Report Hasil SMART",getParameterKriteria());
    }

    @Override
    public void exportHasilSMARTExcel() {
        exportExcel("ReportHasilSMART", "Save Report Hasil SMART",getParameterKriteria());
    }
    
    @Override
    public void previewRanking() {
        preview("ReportRanking", getParameterKriteria());
    }

    @Override
    public void exportRankingPDF() {
        exportPDF("ReportRanking", "Save Report Ranking SAW dan SMART",getParameterKriteria());
    }

    @Override
    public void exportRankingExcel() {
        exportExcel("ReportRanking", "Save Report Ranking SAW dan SMART",getParameterKriteria());
    }
    
    private JasperPrint getReport(String reportName, Map<String, Object> params) throws Exception {
        String reportPath = "src/com/spk/report/" + reportName + ".jasper";

        if (params == null) {
            params = new HashMap<>();
        }

        return JasperFillManager.fillReport(reportPath, params, conn);
    }
    
    private void preview(String reportName, Map<String, Object> parameters) {
        try {

            JasperPrint print = getReport(reportName, parameters);

            UIManager.put("ComboBox.padding", new Insets(0, 10, 0, 0));

            JasperViewer viewer = new JasperViewer(print, false);
            viewer.setExtendedState(JasperViewer.MAXIMIZED_BOTH);
            viewer.setVisible(true);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, e.getMessage());
        }
    }
    
    private void exportPDF(String reportName, String fileName,Map<String, Object> parameters) {

        try {
            Date date = new Date();
            String exportDate = new SimpleDateFormat("yyyyMMdd").format(date);

            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Save Report");
            fileChooser.setFileFilter(new FileNameExtensionFilter("PDF Files", "pdf"));
            fileChooser.setSelectedFile(new File(fileName + " " + exportDate + ".pdf"));

            if (fileChooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) {
                return;
            }

            String exportPath = fileChooser.getSelectedFile().getAbsolutePath();
            if (!exportPath.toLowerCase().endsWith(".pdf")) {
                exportPath += ".pdf";
            }

            File fileToSave = new File(exportPath);
            if (fileToSave.exists()) {
                int confirm = JOptionPane.showConfirmDialog(
                        null,
                        "The file already exists. Do you want to overwrite it?",
                        "Overwrite Confirmation",
                        JOptionPane.YES_NO_OPTION);

                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }
            }

            JasperPrint print = getReport(reportName, parameters);

            JRPdfExporter exporter = new JRPdfExporter();
            exporter.setExporterInput(new SimpleExporterInput(print));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(exportPath));
            exporter.exportReport();

            JOptionPane.showMessageDialog(
                    null,
                    "Report successfully exported to : " + exportPath,
                    "Information",
                    JOptionPane.INFORMATION_MESSAGE);

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(new File(exportPath));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void exportExcel(String reportName,String fileName,Map<String, Object> parameters) {

        try {
            Date date = new Date();
            String exportDate = new SimpleDateFormat("yyyyMMdd").format(date);

            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Save Report");
            fileChooser.setFileFilter(new FileNameExtensionFilter("Excel Files", "xlsx"));
            fileChooser.setSelectedFile(new File(fileName + " " + exportDate + ".xlsx"));

            if (fileChooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) {
                return;
            }

            String exportPath = fileChooser.getSelectedFile().getAbsolutePath();

            if (!exportPath.toLowerCase().endsWith(".xlsx")) {
                exportPath += ".xlsx";
            }

            File fileToSave = new File(exportPath);
            if (fileToSave.exists()) {
                int confirm = JOptionPane.showConfirmDialog(
                        null,
                        "The file already exists. Do you want to overwrite it?",
                        "Overwrite Confirmation",
                        JOptionPane.YES_NO_OPTION);

                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }
            }

            if (parameters == null) {
                parameters = new HashMap<>();
            }

            parameters.put("REPORT_FORMAT", "XLSX");

            JasperPrint print = getReport(reportName, parameters);

            JRXlsxExporter exporter = new JRXlsxExporter();
            exporter.setExporterInput(new SimpleExporterInput(print));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(exportPath));

            SimpleXlsxReportConfiguration configuration = new SimpleXlsxReportConfiguration();
            configuration.setRemoveEmptySpaceBetweenRows(true);
            configuration.setOnePagePerSheet(false);
            configuration.setDetectCellType(true);

            exporter.setConfiguration(configuration);
            exporter.exportReport();

            JOptionPane.showMessageDialog(
                    null,
                    "Report successfully exported to : " + exportPath,
                    "Information",
                    JOptionPane.INFORMATION_MESSAGE);

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(new File(exportPath));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private Map<String, Object> getParameterKriteria() {
        Map<String, Object> parameters = new HashMap<>();

        parameters.put("header1", listKriteria.size() > 0 ? listKriteria.get(0).getNamaKriteria() : "");
        parameters.put("header2", listKriteria.size() > 1 ? listKriteria.get(1).getNamaKriteria() : "");
        parameters.put("header3", listKriteria.size() > 2 ? listKriteria.get(2).getNamaKriteria() : "");
        parameters.put("header4", listKriteria.size() > 3 ? listKriteria.get(3).getNamaKriteria() : "");
        parameters.put("header5", listKriteria.size() > 4 ? listKriteria.get(4).getNamaKriteria() : "");
        parameters.put("header6", listKriteria.size() > 5 ? listKriteria.get(5).getNamaKriteria() : "");

        return parameters;
    }
}
