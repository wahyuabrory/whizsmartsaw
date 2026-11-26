package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppException;
import java.awt.Color;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Dialog tambah / ubah periode evaluasi kepuasan pelanggan.
 */
public class PeriodDialog extends JPanel {

    private final EvaluationPeriod editing;
    private final Consumer<EvaluationPeriod> onSaved;

    private JTextField txtCode;
    private JTextField txtTitle;
    private JTextField txtStartDate;
    private JTextField txtEndDate;
    private JCheckBox chkActive;

    public static void showDialog(EvaluationPeriod editing, Consumer<EvaluationPeriod> onSaved) {
        PeriodDialog content = new PeriodDialog(editing, onSaved);
        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        String title = editing == null ? "Buat Periode Evaluasi Baru" : "Ubah Periode " + editing.getPeriodCode();
        ModalDialog.showModal(NavigationManager.getMainFrame(), new ModalBorder(content, title), option);
    }

    private PeriodDialog(EvaluationPeriod editing, Consumer<EvaluationPeriod> onSaved) {
        this.editing = editing;
        this.onSaved = onSaved;
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap, insets 8 30 14 30, width 460", "[fill]", "[]6[]10[]6[]10[]6[]10[]6[]10[]14[]"));

        LocalDate today = LocalDate.now();
        JLabel lbCode = new JLabel("Kode Periode (mis. 2026-Q4)");
        txtCode = new JTextField();
        txtCode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: 2026-Q4 atau 2026-11");

        JLabel lbTitle = new JLabel("Judul Periode Evaluasi");
        txtTitle = new JTextField();
        txtTitle.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Evaluasi Triwulan IV 2026");

        JLabel lbStart = new JLabel("Tanggal Mulai (YYYY-MM-DD)");
        txtStartDate = new JTextField(today.withDayOfMonth(1).toString());

        JLabel lbEnd = new JLabel("Tanggal Selesai (YYYY-MM-DD)");
        txtEndDate = new JTextField(today.toString());

        chkActive = new JCheckBox("Jadikan sebagai periode evaluasi aktif");
        chkActive.setSelected(true);

        if (editing != null) {
            txtCode.setText(editing.getPeriodCode());
            txtTitle.setText(editing.getTitle());
            txtStartDate.setText(editing.getStartDate().toString());
            txtEndDate.setText(editing.getEndDate().toString());
            chkActive.setSelected(editing.isActive());
            chkActive.setEnabled(false);
        }

        JPanel actions = new JPanel(new MigLayout("insets 0", "push[][]"));
        actions.setOpaque(false);

        JButton btnCancel = new JButton("Batal");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Simpan");
        btnSave.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnSave.addActionListener(e -> save());
        FormInputUtil.bindEnterKey(this::save, txtCode, txtTitle, txtStartDate, txtEndDate);

        actions.add(btnCancel, "h 34!");
        actions.add(btnSave, "h 34!");

        add(lbCode);
        add(txtCode, "h 34!");
        add(lbTitle);
        add(txtTitle, "h 34!");
        add(lbStart);
        add(txtStartDate, "h 34!");
        add(lbEnd);
        add(txtEndDate, "h 34!");
        add(chkActive);
        add(actions, "growx");
    }

    private void save() {
        txtCode.putClientProperty(FlatClientProperties.OUTLINE, null);
        txtTitle.putClientProperty(FlatClientProperties.OUTLINE, null);
        txtStartDate.putClientProperty(FlatClientProperties.OUTLINE, null);
        txtEndDate.putClientProperty(FlatClientProperties.OUTLINE, null);

        String code = txtCode.getText().trim();
        String title = txtTitle.getText().trim();
        if (code.isEmpty()) {
            txtCode.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            Toast.show(this, Toast.Type.WARNING, "Kode periode wajib diisi.", AlertUtils.getOptionAlert());
            return;
        }
        if (title.isEmpty()) {
            txtTitle.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            Toast.show(this, Toast.Type.WARNING, "Judul periode wajib diisi.", AlertUtils.getOptionAlert());
            return;
        }

        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = LocalDate.parse(txtStartDate.getText().trim());
        } catch (DateTimeParseException ex) {
            txtStartDate.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            Toast.show(this, Toast.Type.WARNING, "Format tanggal mulai harus YYYY-MM-DD.", AlertUtils.getOptionAlert());
            return;
        }
        try {
            endDate = LocalDate.parse(txtEndDate.getText().trim());
        } catch (DateTimeParseException ex) {
            txtEndDate.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            Toast.show(this, Toast.Type.WARNING, "Format tanggal selesai harus YYYY-MM-DD.", AlertUtils.getOptionAlert());
            return;
        }

        try {
            var evalService = ServiceRegistry.get().evaluationService();
            EvaluationPeriod saved;
            if (editing == null) {
                saved = evalService.createPeriod(code, title, startDate, endDate, chkActive.isSelected());
            } else {
                evalService.updatePeriod(editing.getId(), code, title, startDate, endDate);
                editing.setPeriodCode(code);
                editing.setTitle(title);
                editing.setStartDate(startDate);
                editing.setEndDate(endDate);
                saved = editing;
            }
            ModalDialog.closeAllModal();
            if (onSaved != null) {
                onSaved.accept(saved);
            }
            Toast.show(NavigationManager.getMainFrame(), Toast.Type.SUCCESS,
                    "Periode evaluasi berhasil disimpan.", AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }
}
