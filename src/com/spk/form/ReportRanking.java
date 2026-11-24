package com.spk.form;

import com.spk.dao.RankingDAO;
import com.spk.main.Form;
import com.spk.model.Pagination;
import com.spk.service.RankingService;
import com.spk.utils.AppResources;
import com.spk.utils.TabelUtils;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.spk.dao.NilaiAlternatifDAO;
import com.spk.dao.ReportDAO;
import com.spk.model.Ranking;
import com.spk.service.NilaiAlternatifService;
import com.spk.service.ReportService;
import com.spk.tablemodel.TabModRanking;
import static com.spk.utils.AlertUtils.getOptionAlert;
import java.awt.Color;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.miginfocom.swing.MigLayout;
import raven.modal.Toast;

public class ReportRanking extends Form{

    private final TabModRanking tblModel = new TabModRanking();
    private final ReportService serviceReport = new ReportDAO();
    private final RankingService serviceRanking = new RankingDAO();
    
    private final JTable tblData = new JTable();
    private JTextField txtSearch;
    
    private JButton btnPreview;
    private JButton btnExportPDF;
    private JButton btnExportExcel;
    
    private Pagination pagination;
    private JLabel lbItemsPerPage = new JLabel("0 - 0 of 0");
    private JLabel lblPageInfo = new JLabel("1 of 1");
    
    public ReportRanking() {
        pagination = new Pagination(25);
        
        init();
    }

    @Override
    public void formOpen() {
        super.formOpen();
        loadData();
        
        updateButtonStatus();
        if (isDataNilaiKosong()) {
            SwingUtilities.invokeLater(() -> {
                Toast.show(this, Toast.Type.INFO, "Data perbandingan ranking masih kosong. Pastikan Anda telah menyimpan hasil perhitungan SAW maupun SMART terlebih dahulu.", getOptionAlert());
            });
        }
    }
    
    private void init() {
        setLayout(new MigLayout("fillx,wrap", "[fill]","[][][][fill, grow]"));
        add(setInfo());
        add(createSeparator(), "span, growx, height 2!, gapx 10 10");
        add(setButton());
        add(setTableData());
    }
    
    private JSeparator createSeparator() {
        JSeparator separator = new JSeparator();
        separator.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(206,206,206);");
        return separator;
    }
    
    private JPanel setInfo() {
        JPanel panel = new JPanel(new MigLayout("fill","[][]push[]"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10");
        
        JLabel imageLogo = new JLabel();
        imageLogo.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "ranking.svg", 0.4f));
        
        JLabel lbTItle = new JLabel("Laporan Ranking");
        lbTItle.putClientProperty(FlatClientProperties.STYLE, "font:bold 18");
        
        JLabel lbBreadcrumb = new JLabel("Laporan > Laporan Ranking");
        lbBreadcrumb.putClientProperty(FlatClientProperties.STYLE, "font:14;foreground:rgb(120,120,120)");
        
        panel.add(imageLogo);
        panel.add(lbTItle);
        panel.add(lbBreadcrumb);
        return panel;
    }
    
    private JPanel setButton(){
        JPanel panel = new JPanel(new MigLayout("wrap","[][][]push[]"));
        panel.putClientProperty(FlatClientProperties.STYLE, "" +
                "arc:10");
        
        btnPreview = new JButton("Preview");
        btnPreview.putClientProperty(FlatClientProperties.STYLE, ""
                + "background:@accentColor;"
                + "foreground:rgb(255,255,255);"
                + "disabledBackground:@accentColor;"
                + "disabledText:rgb(255,255,255)");
        btnPreview.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "preview.svg", 0.4f));
        btnPreview.setIconTextGap(5);
        btnPreview.addActionListener((e) -> serviceReport.previewRanking());
        
        btnExportPDF = new JButton("PDF");
        btnExportPDF.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "pdf.svg", 0.4f));
        btnExportPDF.setIconTextGap(5);
        btnExportPDF.addActionListener((e) -> serviceReport.exportRankingPDF());
        
        btnExportExcel = new JButton("Excel");
        btnExportExcel.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "xls.svg", 0.4f));
        btnExportExcel.setIconTextGap(5);
        btnExportExcel.addActionListener((e) -> serviceReport.exportRankingExcel());
        
        txtSearch = new JTextField();
        txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Search...");
        txtSearch.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        txtSearch.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, 
                new FlatSVGIcon("raven/modal/demo/icons/search.svg", 0.4f));
        txtSearch.addKeyListener(new KeyAdapter(){
            @Override
            public void keyReleased(KeyEvent e) {
                searchData();
            }
        });
        
        panel.add(btnPreview,"hmin 30, wmin 50");
        panel.add(btnExportPDF,"hmin 30, wmin 50");
        panel.add(btnExportExcel,"hmin 30, wmin 50");
        panel.add(txtSearch, "width 300, height 30, gapx 8");
        return panel;
    }
    
    private JPanel setTableData() {
        JPanel panel = new JPanel(new MigLayout("fill, insets 5 0 5 0","fill","fill"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");
        
        loadData();
        setTableProperties();
        
        JPanel panelSeparator = new JPanel(new MigLayout("debug, insets 5 0 5 0"));
        panelSeparator.putClientProperty(FlatClientProperties.STYLE, "background:rgb(206,206,206)");
        
        JScrollPane scroll = new JScrollPane(tblData);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        
        panel.add(scroll);
        panel.add(setPagination(),"dock south");
        return panel;
    }

    private JPanel setPagination(){
        JPanel panel = new JPanel(new MigLayout("fillx, insets 5 10 5 10", "[grow][right]", "center"));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(206,206,206)));
        
        lbItemsPerPage.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(100,100,100)");
        lblPageInfo.putClientProperty(FlatClientProperties.STYLE, "foreground:rgb(100,100,100)");
        
        JButton btnFirstPage = new JButton();
        btnFirstPage.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "first_page.svg",0.4f));
        btnFirstPage.putClientProperty(FlatClientProperties.STYLE, "arc:10;borderWidth:0;foreground:rgb(206,206,206)");
        btnFirstPage.addActionListener((e) -> {
            pagination.firstPage();
            loadData();
        });
        
        JButton btnBefore = new JButton();
        btnBefore.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "before.svg",0.4f));
        btnBefore.putClientProperty(FlatClientProperties.STYLE, "arc:10;borderWidth:0");
        btnBefore.addActionListener((e) -> {
            pagination.previousPage();
            loadData();
        });
        
        JButton btnNext = new JButton();
        btnNext.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "next.svg",0.4f));
        btnNext.putClientProperty(FlatClientProperties.STYLE, "arc:10;borderWidth:0");
        btnNext.addActionListener((e) -> {
            pagination.nextPage();
            loadData();
        });
        
        JButton btnLastPage = new JButton();
        btnLastPage.setIcon(new FlatSVGIcon(AppResources.ICON_BASE + "last_page.svg",0.4f));
        btnLastPage.putClientProperty(FlatClientProperties.STYLE, "arc:10;borderWidth:0");
        btnLastPage.addActionListener((e) -> {
            pagination.lastPage();
            loadData();
        });
        
        panel.add(lbItemsPerPage);
        panel.add(btnFirstPage,"hmin 20, wmin 20");
        panel.add(btnBefore,"hmin 20, wmin 20");
        panel.add(lblPageInfo);
        panel.add(btnNext,"hmin 20, wmin 20");
        panel.add(btnLastPage,"hmin 20, wmin 20");
        
        return panel;
    }
    
    private void setTableProperties() {
        TabelUtils.setColumnWidths(tblData, new int[]{0}, new int[]{50});
        TabelUtils.setHeaderAlignment(tblData, new int[]{0}, new int[]{JLabel.CENTER}, JLabel.LEFT);
        TabelUtils.setColumnAlignment(tblData, new int[]{0}, JLabel.CENTER);
        
        tblData.putClientProperty(FlatClientProperties.STYLE, ""
                + "showHorizontalLines:true;"
                + "intercellSpacing:0,1");
    }
    
    private void updateTable(boolean isSearch) {
        String keyword = txtSearch.getText();

        int totalItems = serviceRanking.getTotalItemsRanking(keyword);
        pagination.setTotalItems(totalItems);

        List<Ranking> list;
        if (isSearch) {
            list = serviceRanking.searchDataRanking(keyword, pagination.getItemsPerPage(), pagination.getCurrentPage());
        } else {
            list = serviceRanking.getDataRanking(pagination.getItemsPerPage(), pagination.getCurrentPage());
        }

        tblModel.setData(list);
        int offset = (pagination.getCurrentPage() - 1) * pagination.getItemsPerPage();
        tblModel.setRowOffset(offset);
        tblData.setModel(tblModel);

        int start = offset + 1;
        int end = Math.min(pagination.getCurrentPage() * pagination.getItemsPerPage(), totalItems);

        lbItemsPerPage.setText(totalItems > 0 ? start + " - " + end + " of " + totalItems : "0 - 0 of 0");
        lblPageInfo.setText(pagination.getCurrentPage() + " of " + pagination.getTotalPages());
    }

    private void loadData() { 
        updateTable(false); 
        updateButtonStatus();
    }
    
    private void searchData() { 
        updateTable(true); 
    }
    
    private void updateButtonStatus() {
        boolean isEmpty = tblData.getRowCount() == 0;
        btnPreview.setEnabled(!isEmpty);
        btnExportPDF.setEnabled(!isEmpty);
        btnExportExcel.setEnabled(!isEmpty);
    }
    
    private boolean isDataNilaiKosong() {
        return tblData.getRowCount() == 0;
    }
}
