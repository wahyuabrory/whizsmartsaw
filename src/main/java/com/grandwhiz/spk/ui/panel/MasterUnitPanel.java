package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.QuestionnaireItemView;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.service.MasterDataService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.ServiceUnitDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Layar 3 (Iterasi 2: EV-02, EV-06, EV-07, EV-08):
 * Master Unit Pelayanan & Aspek Kuesioner yang menyesuaikan kriteria aktif secara dinamis,
 * header tabel selaras isi sel, ringkasan total baris, serta kalibrasi resolusi 1024x680.
 */
public class MasterUnitPanel extends BaseForm {

    private final DefaultTableModel unitModel = new DefaultTableModel(
            new Object[]{"ID", "Kode", "Nama Unit Pelayanan Hotel", "Deskripsi Cakupan Layanan", "Urutan", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable unitTable = new JTable(unitModel);
    private final JTextField txtSearchUnit = new JTextField();
    private final JLabel lbUnitTotal = new JLabel("Total Data: 0 unit pelayanan");

    private final JLabel lbCriteriaBanner = new JLabel();
    private final JComboBox<Object> filterUnitCombo = new JComboBox<>();
    private final DefaultTableModel aspectModel = new DefaultTableModel(
            new Object[]{"ID", "Butir", "Unit", "Kriteria", "Uraian Aspek Pernyataan Kuesioner", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable aspectTable = new JTable(aspectModel);
    private final JLabel lbAspectTotal = new JLabel("Total Data: 0 butir kuesioner");

    private List<ServiceUnit> allUnits = List.of();
    private List<QuestionnaireItemView> currentItems = List.of();

    public MasterUnitPanel() {
        setLayout(new MigLayout("wrap, fill, insets 12 16 12 16", "[0, grow, fill]", "[pref!]10[0, grow, fill]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Master Unit Layanan & Pertanyaan Kuesioner",
                "MASTER > Unit & Aspek Penilaian",
                "unit.svg"), "growx");

        JTabbedPane tabs = new JTabbedPane();
        tabs.setMinimumSize(new Dimension(0, 0));
        tabs.setBackground(ThemePalette.SURFACE);
        tabs.putClientProperty(FlatClientProperties.STYLE, "tabType:underlined;font:bold 13");
        tabs.addTab("1. Daftar Unit Pelayanan", buildUnitsTab());
        tabs.addTab("2. Uraian Pertanyaan Kuesioner", buildAspectsTab());

        JPanel wrapper = new JPanel(new MigLayout("fill, insets 12 14 12 14", "[0, grow, fill]", "[0, grow, fill]"));
        wrapper.setBackground(ThemePalette.SURFACE);
        wrapper.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        wrapper.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));
        wrapper.add(tabs, "grow, push");
        add(wrapper, "grow, push");

        subscribeEvent(EventType.ALTERNATIVES_UPDATED, e -> reloadAll());
        subscribeEvent(EventType.CRITERIA_UPDATED, e -> reloadAll());
    }

    private JPanel buildUnitsTab() {
        JPanel p = new JPanel(new MigLayout("wrap, fill, insets 10 0 0 0", "[0, grow, fill]", "[pref!]8[0, grow, fill]8[pref!]"));
        p.setOpaque(false);

        JPanel toolbar = new JPanel(new MigLayout("fillx, novisualpadding, insets 0", "[pref!]6[pref!]6[pref!][0, grow][150:200:250]", "[center]"));
        toolbar.setOpaque(false);

        JButton btnAdd = new JButton("Tambah Unit", SvgIconUtil.white("add_white.svg", 14));
        btnAdd.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:7,12,7,12");
        btnAdd.addActionListener(e -> openUnitDialog(null));

        JButton btnEdit = new JButton("Ubah Unit", SvgIconUtil.navy("edit.svg", 14));
        btnEdit.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:7,12,7,12");
        btnEdit.addActionListener(e -> {
            ServiceUnit selected = getSelectedUnit();
            if (selected == null) {
                AlertUtils.toastWarning(this, "Pilih satu unit pelayanan pada tabel terlebih dahulu.");
                return;
            }
            openUnitDialog(selected);
        });

        JButton btnToggle = new JButton("Aktif / Nonaktifkan", SvgIconUtil.navy("toggle.svg", 14));
        btnToggle.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:7,12,7,12");
        btnToggle.addActionListener(e -> handleToggleUnit());

        txtSearchUnit.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari kode atau nama unit...");
        txtSearchUnit.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, SvgIconUtil.muted("search.svg", 15));
        txtSearchUnit.setMinimumSize(new Dimension(0, 34));
        txtSearchUnit.setPreferredSize(new Dimension(220, 34));
        txtSearchUnit.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterUnitsTable(); }
            @Override public void removeUpdate(DocumentEvent e) { filterUnitsTable(); }
            @Override public void changedUpdate(DocumentEvent e) { filterUnitsTable(); }
        });

        toolbar.add(btnAdd);
        toolbar.add(btnEdit);
        toolbar.add(btnToggle);
        toolbar.add(new JLabel(), "growx");
        toolbar.add(txtSearchUnit);
        p.add(toolbar, "growx");

        TableStyleUtil.applyDefaultStyle(unitTable);
        hideColumn(unitTable, 0);
        unitTable.getColumnModel().getColumn(1).setPreferredWidth(64);
        unitTable.getColumnModel().getColumn(2).setPreferredWidth(210);
        unitTable.getColumnModel().getColumn(3).setPreferredWidth(320);
        unitTable.getColumnModel().getColumn(4).setPreferredWidth(64);
        unitTable.getColumnModel().getColumn(5).setPreferredWidth(96);
        unitTable.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        unitTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        TableStyleUtil.setColumnAlignment(unitTable, SwingConstants.CENTER, 1);

        JScrollPane scroll = new JScrollPane(unitTable);
        TableStyleUtil.styleScrollPane(scroll);
        p.add(scroll, "grow, push");

        p.add(buildFooterSummary(lbUnitTotal), "growx");
        return p;
    }

    private JPanel buildAspectsTab() {
        JPanel p = new JPanel(new MigLayout("wrap, fill, insets 10 0 0 0", "[0, grow, fill]", "[pref!]8[pref!]8[0, grow, fill]8[pref!]"));
        p.setOpaque(false);

        lbCriteriaBanner.setOpaque(true);
        lbCriteriaBanner.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        lbCriteriaBanner.setForeground(ThemePalette.ACCENT_NAVY);
        lbCriteriaBanner.putClientProperty(FlatClientProperties.STYLE, "font:12;arc:8");
        lbCriteriaBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        refreshCriteriaBanner();

        JPanel toolbar = new JPanel(new MigLayout("fillx, novisualpadding, insets 0", "[pref!]8[170:240:300][0, grow][pref!]", "[center]"));
        toolbar.setOpaque(false);
        JLabel lbFilter = new JLabel("Filter Unit:");
        lbFilter.setForeground(ThemePalette.TEXT_SECONDARY);
        lbFilter.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        FormInputUtil.bindFieldLabel(lbFilter, filterUnitCombo);

        filterUnitCombo.setMinimumSize(new Dimension(0, 34));
        filterUnitCombo.setPreferredSize(new Dimension(250, 34));
        filterUnitCombo.addActionListener(e -> loadAspectsTable());

        JButton btnEditAspect = new JButton("Ubah Uraian Aspek", SvgIconUtil.white("edit.svg", 14));
        btnEditAspect.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:7,12,7,12");
        btnEditAspect.addActionListener(e -> handleEditAspect());

        toolbar.add(lbFilter);
        toolbar.add(filterUnitCombo, "wmin 0, growx");
        toolbar.add(new JLabel(), "growx");
        toolbar.add(btnEditAspect);

        TableStyleUtil.applyDefaultStyle(aspectTable);
        hideColumn(aspectTable, 0);
        aspectTable.getColumnModel().getColumn(1).setPreferredWidth(60);
        aspectTable.getColumnModel().getColumn(2).setPreferredWidth(62);
        aspectTable.getColumnModel().getColumn(3).setPreferredWidth(155);
        aspectTable.getColumnModel().getColumn(4).setPreferredWidth(440);
        aspectTable.getColumnModel().getColumn(5).setPreferredWidth(90);
        aspectTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        TableStyleUtil.setColumnAlignment(aspectTable, SwingConstants.CENTER, 1, 2);

        JScrollPane scroll = new JScrollPane(aspectTable);
        TableStyleUtil.styleScrollPane(scroll);

        p.add(lbCriteriaBanner, "wmin 0, growx");
        p.add(toolbar, "growx");
        p.add(scroll, "grow, push");
        p.add(buildFooterSummary(lbAspectTotal), "growx");
        return p;
    }

    private static JPanel buildFooterSummary(JLabel label) {
        JPanel footer = new JPanel(new MigLayout("fillx, insets 6 10 6 10", "[0, grow]", "[center]"));
        footer.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        footer.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true));
        label.setForeground(ThemePalette.ACCENT_NAVY);
        label.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        footer.add(label, "wmin 0, growx");
        return footer;
    }

    private void refreshCriteriaBanner() {
        List<ServqualCriterion> criteria = ServiceRegistry.getInstance().getMasterDataService().listActiveCriteria();
        StringBuilder sb = new StringBuilder("<html><b>Kriteria Penilaian Aktif (")
                .append(criteria.size()).append("):</b> ");
        for (int i = 0; i < criteria.size(); i++) {
            if (i > 0) sb.append(" &bull; ");
            ServqualCriterion c = criteria.get(i);
            sb.append(c.code()).append(" ").append(c.name())
              .append(" [").append(c.getAttributeLabel()).append("]");
        }
        sb.append("</html>");
        lbCriteriaBanner.setText(sb.toString());
    }

    @Override
    public void formOpen() {
        reloadAll();
    }

    private void reloadAll() {
        refreshCriteriaBanner();
        MasterDataService service = ServiceRegistry.getInstance().getMasterDataService();
        allUnits = service.listAllUnits();
        filterUnitsTable();

        Object previousSelection = filterUnitCombo.getSelectedItem();
        filterUnitCombo.removeAllItems();
        filterUnitCombo.addItem("Semua Unit Pelayanan");
        for (ServiceUnit u : allUnits) {
            filterUnitCombo.addItem(u);
        }
        if (previousSelection instanceof ServiceUnit prev) {
            for (int i = 1; i < filterUnitCombo.getItemCount(); i++) {
                if (filterUnitCombo.getItemAt(i) instanceof ServiceUnit u && u.id() == prev.id()) {
                    filterUnitCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        loadAspectsTable();
    }

    private void filterUnitsTable() {
        String q = txtSearchUnit.getText() == null ? "" : txtSearchUnit.getText().trim().toLowerCase();
        unitModel.setRowCount(0);
        int activeCount = 0;
        for (ServiceUnit u : allUnits) {
            if (u.active()) activeCount++;
            if (!q.isEmpty()
                    && !u.code().toLowerCase().contains(q)
                    && !u.name().toLowerCase().contains(q)) {
                continue;
            }
            unitModel.addRow(new Object[]{
                    u.id(),
                    u.code(),
                    u.name(),
                    u.description(),
                    u.sortOrder(),
                    u.active() ? "Aktif" : "Nonaktif"
            });
        }
        lbUnitTotal.setText("Total Data: " + unitModel.getRowCount() + " unit ditampilkan ("
                + activeCount + " aktif dari " + allUnits.size() + " unit)");
    }

    private void loadAspectsTable() {
        Long filterId = null;
        if (filterUnitCombo.getSelectedItem() instanceof ServiceUnit unit) {
            filterId = unit.id();
        }
        currentItems = ServiceRegistry.getInstance().getMasterDataService().listQuestionnaireItems(filterId);
        aspectModel.setRowCount(0);
        long activeItems = 0;
        for (QuestionnaireItemView item : currentItems) {
            if (item.active()) activeItems++;
            aspectModel.addRow(new Object[]{
                    item.id(),
                    item.itemCode(),
                    item.unitCode(),
                    item.criteriaCode() + " - " + item.criteriaName(),
                    item.aspectStatement(),
                    item.active() ? "Aktif" : "Nonaktif"
            });
        }
        lbAspectTotal.setText("Total Data: " + currentItems.size() + " butir kuesioner ("
                + activeItems + " aktif)");
    }

    private ServiceUnit getSelectedUnit() {
        int row = unitTable.getSelectedRow();
        if (row < 0) return null;
        long id = ((Number) unitModel.getValueAt(row, 0)).longValue();
        return allUnits.stream().filter(u -> u.id() == id).findFirst().orElse(null);
    }

    private void openUnitDialog(ServiceUnit existing) {
        ServiceUnitDialog dialog = new ServiceUnitDialog(existing, allUnits.size() + 1, this::reloadAll);
        String title = existing == null ? "Tambah Unit Pelayanan Baru" : "Ubah Unit Pelayanan " + existing.code();
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new ModalBorder(dialog, title, ModalBorder.DEFAULT_OPTION, null),
                AlertUtils.defaultOption());
    }

    private void handleToggleUnit() {
        ServiceUnit selected = getSelectedUnit();
        if (selected == null) {
            AlertUtils.toastWarning(this, "Pilih unit pelayanan terlebih dahulu.");
            return;
        }
        boolean targetActive = !selected.active();
        String msg = targetActive
                ? "Aktifkan kembali unit " + selected.code() + " - " + selected.name() + "?"
                : "Nonaktifkan unit " + selected.code() + " - " + selected.name()
                  + "? (Data riwayat periode selesai tetap tersimpan utuh)";
        AlertUtils.confirmDanger(NavigationManager.getMainFrame(), "Konfirmasi Status Unit", msg, () -> {
            try {
                boolean usedInFinal = ServiceRegistry.getInstance()
                        .getMasterDataService().toggleUnitActive(selected.id(), targetActive);
                AlertUtils.toastSuccess(this,
                        usedInFinal && !targetActive
                                ? "Unit " + selected.code() + " dinonaktifkan sementara; arsip periode sebelumnya tetap utuh."
                                : "Status unit " + selected.code() + " berhasil diperbarui.");
                reloadAll();
            } catch (ValidationException ex) {
                AlertUtils.toastError(this, ex.getMessage());
            }
        });
    }

    private void handleEditAspect() {
        int row = aspectTable.getSelectedRow();
        if (row < 0) {
            AlertUtils.toastWarning(this, "Pilih satu butir aspek kuesioner pada tabel terlebih dahulu.");
            return;
        }
        long id = ((Number) aspectModel.getValueAt(row, 0)).longValue();
        QuestionnaireItemView item = currentItems.stream().filter(q -> q.id() == id).findFirst().orElse(null);
        if (item == null) return;

        JTextArea area = new JTextArea(item.aspectStatement(), 4, 44);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JScrollPane sp = new JScrollPane(area);
        int opt = JOptionPane.showConfirmDialog(
                this, sp,
                "Ubah Uraian Aspek " + item.itemCode() + " (" + item.unitCode() + " - " + item.criteriaCode() + ")",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (opt == JOptionPane.OK_OPTION) {
            try {
                ServiceRegistry.getInstance().getMasterDataService()
                        .updateQuestionnaireAspect(item.id(), area.getText());
                AlertUtils.toastSuccess(this, "Uraian aspek " + item.itemCode() + " berhasil diperbarui.");
                loadAspectsTable();
            } catch (ValidationException ex) {
                AlertUtils.toastError(this, ex.getMessage());
            }
        }
    }
}
