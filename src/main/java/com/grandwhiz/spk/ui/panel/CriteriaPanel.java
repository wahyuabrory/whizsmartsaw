package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.MessageModal;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.CriterionDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.AppException;
import com.grandwhiz.spk.util.NumberFormatUtil;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Manajemen kriteria SERVQUAL dan pembobotan SMART dengan pratinjau normalisasi real-time (F3, FR-03).
 */
public class CriteriaPanel extends BaseForm {

    private List<Criterion> currentCriteria = new ArrayList<>();
    private DefaultTableModel tableModel;
    private JTable tblCriteria;
    private JLabel lbLiveSummary;
    private boolean updatingModel = false;

    public CriteriaPanel() {
        init();
        AppEventBus.subscribe(EventType.CRITERIA_UPDATED, e -> loadData());
    }

    @Override
    public void formOpen() {
        super.formOpen();
        loadData();
    }

    private void init() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]12[]12[grow,fill]"));

        add(new PageHeaderPanel("kriteria.svg", "Kriteria SERVQUAL & Bobot SMART", "MASTER > Kriteria & Bobot"));

        JPanel toolbarCard = new JPanel(new MigLayout("insets 10 14 10 14, gapx 8", "[][][]push[]", "[]"));
        toolbarCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JButton btnAdd = new JButton("Tambah Kriteria", SvgIconUtil.icon("add_white.svg", 0.8f));
        btnAdd.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnAdd.addActionListener(e -> CriterionDialog.showDialog(null, this::loadData));

        JButton btnEdit = new JButton("Ubah Detail", SvgIconUtil.icon("edit.svg", 0.4f));
        btnEdit.addActionListener(e -> editSelected());

        JButton btnToggle = new JButton("Aktif / Nonaktifkan", SvgIconUtil.icon("reset.svg", 0.4f));
        btnToggle.addActionListener(e -> toggleSelectedActive());

        JButton btnSaveWeights = new JButton("Simpan Bobot & Tipe SMART", SvgIconUtil.icon("save_white.svg", 0.7f));
        btnSaveWeights.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnSaveWeights.addActionListener(e -> saveTableEdits());

        toolbarCard.add(btnAdd, "h 34!");
        toolbarCard.add(btnEdit, "h 34!");
        toolbarCard.add(btnToggle, "h 34!");
        toolbarCard.add(btnSaveWeights, "h 34!");

        JPanel tableCard = new JPanel(new MigLayout("fill, wrap, insets 14", "[grow,fill]", "[][grow,fill][]"));
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel lbHint = new JLabel(
                "Tip: Klik langsung kolom 'Tipe' atau 'Bobot Mentah (1-100)' untuk melihat pratinjau bobot SMART (Wj) secara langsung, lalu tekan Simpan.");
        lbHint.setForeground(ThemePalette.TEXT_SECONDARY);
        lbHint.putClientProperty(FlatClientProperties.STYLE, "font:12");

        tableModel = new DefaultTableModel(
                new Object[]{"Kode", "Nama Dimensi SERVQUAL", "Tipe", "Bobot Mentah (1-100)", "Pratinjau Wj", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2 || column == 3;
            }
        };
        tableModel.addTableModelListener(e -> {
            if (!updatingModel && e.getColumn() == 3 || (!updatingModel && e.getColumn() == 2)) {
                recalculateLivePreview();
            }
        });

        tblCriteria = new JTable(tableModel);
        tblCriteria.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblCriteria.getTableHeader().setReorderingAllowed(false);
        tblCriteria.setRowHeight(36);
        tblCriteria.putClientProperty(FlatClientProperties.STYLE, "showHorizontalLines:true;intercellSpacing:0,1");

        TableStyleUtil.setColumnWidths(tblCriteria, new int[]{0, 2, 3, 4, 5}, new int[]{70, 120, 160, 130, 110});
        TableStyleUtil.setHeaderAlignment(tblCriteria,
                new int[]{0, 2, 3, 4, 5},
                new int[]{JLabel.CENTER, JLabel.CENTER, JLabel.RIGHT, JLabel.RIGHT, JLabel.CENTER},
                JLabel.LEFT);

        tblCriteria.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        tblCriteria.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(new JComboBox<>(CriterionType.values())));
        tblCriteria.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        tblCriteria.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        tblCriteria.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());

        JScrollPane scroll = new JScrollPane(tblCriteria);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        lbLiveSummary = new JLabel("Total Bobot Mentah: - | Total ΣWj: -");
        lbLiveSummary.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        tableCard.add(lbHint);
        tableCard.add(scroll, "grow");
        tableCard.add(lbLiveSummary, "right");

        add(toolbarCard);
        add(tableCard, "grow");
    }

    private void loadData() {
        currentCriteria = ServiceRegistry.get().masterDataService().listAllCriteria();
        updatingModel = true;
        try {
            tableModel.setRowCount(0);
            for (Criterion c : currentCriteria) {
                tableModel.addRow(new Object[]{
                        c.getCode(),
                        c.getName(),
                        c.getType().getCode(),
                        c.getRawWeight(),
                        c.isActive() ? c.getNormalizedWeight() : 0.0,
                        c.isActive() ? "Aktif" : "Nonaktif"
                });
            }
        } finally {
            updatingModel = false;
        }
        recalculateLivePreview();
    }

    private void recalculateLivePreview() {
        updatingModel = true;
        try {
            double totalActiveRaw = 0.0;
            boolean valid = true;
            double[] parsedWeights = new double[currentCriteria.size()];

            for (int i = 0; i < currentCriteria.size(); i++) {
                Criterion c = currentCriteria.get(i);
                Object rawObj = tableModel.getValueAt(i, 3);
                double w = parseWeight(rawObj);
                if (Double.isNaN(w) || w < 1.0 || w > 100.0) {
                    valid = false;
                } else if (c.isActive()) {
                    parsedWeights[i] = w;
                    totalActiveRaw += w;
                }
            }

            if (!valid || totalActiveRaw <= 0.0) {
                for (int i = 0; i < currentCriteria.size(); i++) {
                    tableModel.setValueAt(0.0, i, 4);
                }
                lbLiveSummary.setForeground(ThemePalette.RANK_PRIORITY_FG);
                lbLiveSummary.setText("Periksa bobot: setiap nilai bobot mentah wajib berupa angka 1.00 - 100.00.");
                return;
            }

            double sumNormalized = 0.0;
            for (int i = 0; i < currentCriteria.size(); i++) {
                if (currentCriteria.get(i).isActive()) {
                    double norm = parsedWeights[i] / totalActiveRaw;
                    sumNormalized += norm;
                    tableModel.setValueAt(norm, i, 4);
                } else {
                    tableModel.setValueAt(0.0, i, 4);
                }
            }
            lbLiveSummary.setForeground(ThemePalette.RANK_EXCELLENT_FG);
            lbLiveSummary.setText(String.format(
                    "Total Bobot Mentah Aktif: %s  |  Total Normalisasi SMART (ΣWj): %s",
                    NumberFormatUtil.formatScore(totalActiveRaw),
                    NumberFormatUtil.formatDecimal4(sumNormalized)));
        } finally {
            updatingModel = false;
        }
    }

    private void saveTableEdits() {
        if (tblCriteria.isEditing() && tblCriteria.getCellEditor() != null) {
            tblCriteria.getCellEditor().stopCellEditing();
        }
        try {
            List<Criterion> updated = new ArrayList<>(currentCriteria.size());
            for (int i = 0; i < currentCriteria.size(); i++) {
                Criterion orig = currentCriteria.get(i);
                Object typeObj = tableModel.getValueAt(i, 2);
                CriterionType type = typeObj instanceof CriterionType ct
                        ? ct
                        : CriterionType.fromCode(String.valueOf(typeObj));
                double w = parseWeight(tableModel.getValueAt(i, 3));
                if (Double.isNaN(w) || w < 1.0 || w > 100.0) {
                    Toast.show(this, Toast.Type.WARNING,
                            "Bobot kriteria " + orig.getCode() + " harus bernilai 1 sampai 100.",
                            AlertUtils.getOptionAlert());
                    return;
                }
                Criterion copy = new Criterion(
                        orig.getId(), orig.getCode(), orig.getName(), orig.getDescription(),
                        type, w, orig.getNormalizedWeight(), orig.isActive());
                updated.add(copy);
            }
            ServiceRegistry.get().masterDataService().updateCriteriaWeightsAndTypes(updated);
            loadData();
            Toast.show(this, Toast.Type.SUCCESS,
                    "Bobot SMART dan tipe kriteria berhasil diperbarui (ΣWj = 1.0000).",
                    AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void editSelected() {
        int row = tblCriteria.getSelectedRow();
        if (row < 0) {
            Toast.show(this, Toast.Type.INFO, "Pilih kriteria pada tabel terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        CriterionDialog.showDialog(currentCriteria.get(row), this::loadData);
    }

    private void toggleSelectedActive() {
        int row = tblCriteria.getSelectedRow();
        if (row < 0) {
            Toast.show(this, Toast.Type.INFO, "Pilih kriteria pada tabel terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        Criterion selected = currentCriteria.get(row);
        boolean nextActive = !selected.isActive();
        String verb = nextActive ? "mengaktifkan" : "menonaktifkan";

        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new MessageModal(
                        MessageModal.Type.WARNING,
                        "Yakin ingin " + verb + " kriteria " + selected.getCode() + " (" + selected.getName() + ")?\n"
                                + "Bobot SMART kriteria aktif lainnya akan disesuaikan ulang secara otomatis.",
                        "Konfirmasi Status Kriteria",
                        ModalBorder.YES_NO_OPTION,
                        (controller, action) -> {
                            if (action == ModalBorder.YES_OPTION) {
                                try {
                                    ServiceRegistry.get().masterDataService().setCriterionActive(selected.getId(), nextActive);
                                    loadData();
                                    Toast.show(CriteriaPanel.this, Toast.Type.SUCCESS,
                                            "Status kriteria berhasil diperbarui.", AlertUtils.getOptionAlert());
                                } catch (AppException ex) {
                                    Toast.show(CriteriaPanel.this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
                                }
                            }
                        }),
                option);
    }

    private double parseWeight(Object value) {
        if (value == null) {
            return Double.NaN;
        }
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return Double.parseDouble(value.toString().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            return Double.NaN;
        }
    }
}
