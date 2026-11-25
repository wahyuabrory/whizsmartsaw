package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.MessageModal;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.AlternativeDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.AppException;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Manajemen alternatif unit pelayanan Hotel Grand Whiz Poins Simatupang (F4, FR-04).
 */
public class AlternativesPanel extends BaseForm {

    private List<ServiceAlternative> allAlternatives = new ArrayList<>();
    private List<ServiceAlternative> visibleAlternatives = new ArrayList<>();
    private DefaultTableModel tableModel;
    private JTable tblAlternatives;
    private JTextField txtSearch;

    public AlternativesPanel() {
        init();
        AppEventBus.subscribe(EventType.ALTERNATIVES_UPDATED, e -> loadData());
    }

    @Override
    public void formOpen() {
        super.formOpen();
        loadData();
    }

    private void init() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]12[]12[grow,fill]"));

        add(new PageHeaderPanel("pelanggan.svg", "Alternatif Layanan Hotel", "MASTER > Alternatif Layanan"));

        JPanel toolbarCard = new JPanel(new MigLayout("insets 10 14 10 14, gapx 8", "[][][]push[260!]", "[]"));
        toolbarCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JButton btnAdd = new JButton("Tambah Layanan", SvgIconUtil.icon("add_white.svg", 0.8f));
        btnAdd.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnAdd.addActionListener(e -> AlternativeDialog.showDialog(null, this::loadData));

        JButton btnEdit = new JButton("Ubah", SvgIconUtil.icon("edit.svg", 0.4f));
        btnEdit.addActionListener(e -> editSelected());

        JButton btnToggle = new JButton("Aktif / Nonaktifkan", SvgIconUtil.icon("reset.svg", 0.4f));
        btnToggle.addActionListener(e -> toggleSelected());

        txtSearch = new JTextField();
        txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari kode atau nama layanan...");
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        toolbarCard.add(btnAdd, "h 34!");
        toolbarCard.add(btnEdit, "h 34!");
        toolbarCard.add(btnToggle, "h 34!");
        toolbarCard.add(txtSearch, "h 34!");

        JPanel tableCard = new JPanel(new MigLayout("fill, insets 14", "[grow,fill]", "[grow,fill]"));
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        tableModel = new DefaultTableModel(new Object[]{"Kode", "Nama Unit Pelayanan", "Deskripsi", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblAlternatives = new JTable(tableModel);
        tblAlternatives.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblAlternatives.getTableHeader().setReorderingAllowed(false);
        tblAlternatives.setRowHeight(36);
        tblAlternatives.putClientProperty(FlatClientProperties.STYLE, "showHorizontalLines:true;intercellSpacing:0,1");

        TableStyleUtil.setColumnWidths(tblAlternatives, new int[]{0, 3}, new int[]{75, 115});
        TableStyleUtil.setHeaderAlignment(tblAlternatives, new int[]{0, 3}, new int[]{JLabel.CENTER, JLabel.CENTER}, JLabel.LEFT);
        tblAlternatives.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());

        JScrollPane scroll = new JScrollPane(tblAlternatives);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        tableCard.add(scroll, "grow");

        add(toolbarCard);
        add(tableCard, "grow");
    }

    private void loadData() {
        allAlternatives = ServiceRegistry.get().masterDataService().listAllAlternatives();
        applyFilter();
    }

    private void applyFilter() {
        String q = txtSearch.getText().trim().toLowerCase(Locale.ROOT);
        visibleAlternatives = new ArrayList<>();
        tableModel.setRowCount(0);

        for (ServiceAlternative alt : allAlternatives) {
            boolean matches = q.isEmpty()
                    || alt.getCode().toLowerCase(Locale.ROOT).contains(q)
                    || alt.getName().toLowerCase(Locale.ROOT).contains(q);
            if (!matches) {
                continue;
            }
            visibleAlternatives.add(alt);
            tableModel.addRow(new Object[]{
                    alt.getCode(),
                    alt.getName(),
                    alt.getDescription() != null ? alt.getDescription() : "",
                    alt.isActive() ? "Aktif" : "Nonaktif"
            });
        }
    }

    private void editSelected() {
        int row = tblAlternatives.getSelectedRow();
        if (row < 0) {
            Toast.show(this, Toast.Type.INFO, "Pilih alternatif layanan terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        AlternativeDialog.showDialog(visibleAlternatives.get(row), this::loadData);
    }

    private void toggleSelected() {
        int row = tblAlternatives.getSelectedRow();
        if (row < 0) {
            Toast.show(this, Toast.Type.INFO, "Pilih alternatif layanan terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        ServiceAlternative selected = visibleAlternatives.get(row);
        boolean nextActive = !selected.isActive();
        String verb = nextActive ? "mengaktifkan" : "menonaktifkan";

        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new MessageModal(
                        MessageModal.Type.WARNING,
                        "Yakin ingin " + verb + " layanan " + selected.getCode() + " (" + selected.getName() + ")?\n"
                                + "Data evaluasi periode historis sebelumnya tetap tersimpan utuh.",
                        "Konfirmasi Status Layanan",
                        ModalBorder.YES_NO_OPTION,
                        (controller, action) -> {
                            if (action == ModalBorder.YES_OPTION) {
                                try {
                                    ServiceRegistry.get().masterDataService().setAlternativeActive(selected.getId(), nextActive);
                                    loadData();
                                    Toast.show(AlternativesPanel.this, Toast.Type.SUCCESS,
                                            "Status layanan berhasil diperbarui.", AlertUtils.getOptionAlert());
                                } catch (AppException ex) {
                                    Toast.show(AlternativesPanel.this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
                                }
                            }
                        }),
                option);
    }
}
