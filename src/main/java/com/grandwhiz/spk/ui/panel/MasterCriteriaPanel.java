package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.service.MasterDataService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.service.SmartSawCalculator;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.CriteriaDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Halaman mandiri MASTER > Kriteria & Bobot (Iterasi 2: EV-01, EV-02, EV-03, EV-07).
 * Mengelola daftar kriteria fleksibel Benefit/Cost, bobot bawaan (default weight 1-100), dan penjaga minimal 2 kriteria aktif.
 */
public class MasterCriteriaPanel extends BaseForm {

    private final DefaultTableModel criteriaModel = new DefaultTableModel(
            new Object[]{"ID", "Kode", "Nama Kriteria Evaluasi", "Tipe Atribut", "Bobot Bawaan", "Proporsi", "Status", "Urutan"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable criteriaTable = new JTable(criteriaModel);
    private final JTextField txtSearch = new JTextField();
    private final JLabel lbSummary = new JLabel("Total Data: 0 kriteria aktif");

    private List<ServqualCriterion> allCriteria = List.of();

    public MasterCriteriaPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]12[0, grow, fill]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Master Kriteria Penilaian & Bobot Bawaan",
                "MASTER > Kriteria & Bobot",
                "kriteria.svg"), "growx");

        JPanel card = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[0, grow, fill]10[pref!]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JPanel toolbar = new JPanel(new MigLayout("fillx, novisualpadding, insets 0", "[pref!]6[pref!]6[pref!]10[150:220:280][0, grow][pref!]", "[center]"));
        toolbar.setOpaque(false);

        JButton btnAdd = new JButton("Tambah Kriteria", SvgIconUtil.white("add_white.svg", 14));
        btnAdd.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:7,12,7,12");
        btnAdd.addActionListener(e -> openCriteriaDialog(null));

        JButton btnEdit = new JButton("Ubah", SvgIconUtil.navy("edit.svg", 14));
        btnEdit.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:7,12,7,12");
        btnEdit.addActionListener(e -> {
            ServqualCriterion selected = getSelectedCriterion();
            if (selected == null) {
                AlertUtils.toastWarning(this, "Pilih salah satu kriteria pada tabel terlebih dahulu.");
                return;
            }
            openCriteriaDialog(selected);
        });

        JButton btnToggle = new JButton("Aktif / Nonaktifkan", SvgIconUtil.navy("toggle.svg", 14));
        btnToggle.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:7,12,7,12");
        btnToggle.addActionListener(e -> handleToggleActive());

        txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari kode atau nama kriteria...");
        txtSearch.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, SvgIconUtil.muted("search.svg", 15));
        txtSearch.setMinimumSize(new Dimension(0, 34));
        txtSearch.setPreferredSize(new Dimension(220, 34));
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { renderTable(); }
            @Override public void removeUpdate(DocumentEvent e) { renderTable(); }
            @Override public void changedUpdate(DocumentEvent e) { renderTable(); }
        });

        JLabel lbGuardInfo = new JLabel("Min. 2 Kriteria Aktif");
        lbGuardInfo.setOpaque(true);
        lbGuardInfo.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        lbGuardInfo.setForeground(ThemePalette.ACCENT_NAVY);
        lbGuardInfo.putClientProperty(FlatClientProperties.STYLE, "font:bold 11;arc:8");
        lbGuardInfo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        toolbar.add(btnAdd);
        toolbar.add(btnEdit);
        toolbar.add(btnToggle);
        toolbar.add(txtSearch, "wmin 0, growx");
        toolbar.add(new JLabel(), "growx");
        toolbar.add(lbGuardInfo);
        card.add(toolbar, "growx");

        TableStyleUtil.applyDefaultStyle(criteriaTable);
        hideColumn(criteriaTable, 0);
        criteriaTable.getColumnModel().getColumn(1).setPreferredWidth(68);
        criteriaTable.getColumnModel().getColumn(2).setPreferredWidth(260);
        criteriaTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        criteriaTable.getColumnModel().getColumn(4).setPreferredWidth(110);
        criteriaTable.getColumnModel().getColumn(5).setPreferredWidth(95);
        criteriaTable.getColumnModel().getColumn(6).setPreferredWidth(95);
        criteriaTable.getColumnModel().getColumn(7).setPreferredWidth(64);

        criteriaTable.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());
        criteriaTable.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        criteriaTable.getColumnModel().getColumn(5).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        criteriaTable.getColumnModel().getColumn(6).setCellRenderer(new StatusBadgeRenderer());
        criteriaTable.getColumnModel().getColumn(7).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        TableStyleUtil.setColumnAlignment(criteriaTable, SwingConstants.CENTER, 1);

        JScrollPane sp = new JScrollPane(criteriaTable);
        TableStyleUtil.styleScrollPane(sp);
        card.add(sp, "grow, push");

        JPanel footer = new JPanel(new MigLayout("fillx, insets 8 12 8 12", "[0, grow]", "[center]"));
        footer.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        footer.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true));
        lbSummary.setForeground(ThemePalette.ACCENT_NAVY);
        lbSummary.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        footer.add(lbSummary, "wmin 0, growx");
        card.add(footer, "growx");

        add(card, "grow, push");
        subscribeEvent(EventType.CRITERIA_UPDATED, e -> loadData());
    }

    @Override
    public void formOpen() {
        loadData();
    }

    private void loadData() {
        MasterDataService service = ServiceRegistry.getInstance().getMasterDataService();
        allCriteria = service.listAllCriteria();
        renderTable();
    }

    private void renderTable() {
        List<ServqualCriterion> activeOnly = allCriteria.stream().filter(ServqualCriterion::active).toList();
        List<PeriodWeight> normalizedDefaults = new SmartSawCalculator().normalizeDefaultWeights(activeOnly);
        Map<Long, Double> propById = new LinkedHashMap<>();
        for (PeriodWeight pw : normalizedDefaults) {
            propById.put(pw.criteriaId(), pw.normalizedWeight());
        }

        String q = txtSearch.getText() == null ? "" : txtSearch.getText().trim().toLowerCase();
        criteriaModel.setRowCount(0);
        for (ServqualCriterion c : allCriteria) {
            if (!q.isEmpty()
                    && !c.code().toLowerCase().contains(q)
                    && !c.name().toLowerCase().contains(q)) {
                continue;
            }
            double prop = c.active() ? propById.getOrDefault(c.id(), 0.0) : 0.0;
            criteriaModel.addRow(new Object[]{
                    c.id(),
                    c.code(),
                    c.name(),
                    c.getAttributeLabel(),
                    c.defaultWeight(),
                    prop,
                    c.active() ? "Aktif" : "Nonaktif",
                    c.sortOrder()
            });
        }

        int sumRaw = activeOnly.stream().mapToInt(ServqualCriterion::defaultWeight).sum();
        double sumProp = normalizedDefaults.stream().mapToDouble(PeriodWeight::normalizedWeight).sum();
        lbSummary.setText("Total Data: " + activeOnly.size() + " kriteria aktif ("
                + allCriteria.size() + " tersimpan) | Akumulasi Bobot Bawaan = " + sumRaw
                + " (Proporsi Total = " + NumberFormatUtil.formatDecimal4(sumProp) + ")");
    }

    private ServqualCriterion getSelectedCriterion() {
        int row = criteriaTable.getSelectedRow();
        if (row < 0) return null;
        long id = ((Number) criteriaModel.getValueAt(row, 0)).longValue();
        return allCriteria.stream().filter(c -> c.id() == id).findFirst().orElse(null);
    }

    private void openCriteriaDialog(ServqualCriterion existing) {
        CriteriaDialog dialog = new CriteriaDialog(existing, allCriteria.size() + 1, this::loadData);
        String title = existing == null ? "Tambah Kriteria Penilaian Baru" : "Ubah Kriteria " + existing.code();
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new ModalBorder(dialog, title, ModalBorder.DEFAULT_OPTION, null),
                AlertUtils.defaultOption());
    }

    private void handleToggleActive() {
        ServqualCriterion selected = getSelectedCriterion();
        if (selected == null) {
            AlertUtils.toastWarning(this, "Pilih kriteria penilaian terlebih dahulu.");
            return;
        }
        boolean targetActive = !selected.active();
        String msg = targetActive
                ? "Aktifkan kembali kriteria " + selected.code() + " - " + selected.name() + "?"
                : "Nonaktifkan kriteria " + selected.code() + " - " + selected.name()
                  + "? (Arsip periode FINAL tetap utuh dan tidak berubah)";
        AlertUtils.confirmDanger(NavigationManager.getMainFrame(), "Konfirmasi Status Kriteria", msg, () -> {
            try {
                boolean usedInFinal = ServiceRegistry.getInstance()
                        .getMasterDataService().toggleCriterionActive(selected.id(), targetActive);
                AlertUtils.toastSuccess(this,
                        usedInFinal && !targetActive
                                ? "Kriteria " + selected.code() + " dinonaktifkan; riwayat periode FINAL tetap terjaga."
                                : "Status kriteria " + selected.code() + " berhasil diperbarui.");
                loadData();
            } catch (ValidationException ex) {
                AlertUtils.toastError(this, ex.getMessage());
            }
        });
    }
}
