package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Dimension;
import java.time.LocalDate;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Dialog Tambah / Ubah Periode Evaluasi (format tanggal YYYY-MM-DD opsional).
 */
public class PeriodDialog extends JPanel {

    private final JTextField txtCode = new JTextField();
    private final JTextField txtName = new JTextField();
    private final JTextField txtStart = new JTextField();
    private final JTextField txtEnd = new JTextField();

    public PeriodDialog(EvaluationPeriod existing, Consumer<EvaluationPeriod> onSaved) {
        setLayout(new MigLayout("wrap 2, fillx, insets 14 24 14 24", "[grow][grow]", "[]4[]10[]4[]10[]4[]16[]"));
        setBackground(ThemePalette.SURFACE);

        txtCode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: 2027-Q1");
        txtCode.setPreferredSize(new Dimension(200, 34));
        txtName.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Evaluasi Layanan Triwulan I 2027");
        txtName.setPreferredSize(new Dimension(380, 34));
        txtStart.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "YYYY-MM-DD (contoh: 2027-01-01)");
        txtStart.setPreferredSize(new Dimension(180, 34));
        txtEnd.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "YYYY-MM-DD (contoh: 2027-03-31)");
        txtEnd.setPreferredSize(new Dimension(180, 34));

        add(FormInputUtil.bindFieldLabel(bold("Kode Periode"), txtCode), "span 2");
        add(txtCode, "span 2, growx");
        add(FormInputUtil.bindFieldLabel(bold("Nama Periode Evaluasi"), txtName), "span 2");
        add(txtName, "span 2, growx");
        add(FormInputUtil.bindFieldLabel(bold("Tanggal Mulai (YYYY-MM-DD)"), txtStart), "");
        add(FormInputUtil.bindFieldLabel(bold("Tanggal Selesai (YYYY-MM-DD)"), txtEnd), "");
        add(txtStart, "growx");
        add(txtEnd, "growx");

        if (existing != null) {
            txtCode.setText(existing.periodCode());
            txtName.setText(existing.periodName());
            if (existing.startDate() != null) txtStart.setText(existing.startDate().toString());
            if (existing.endDate() != null) txtEnd.setText(existing.endDate().toString());
        } else {
            LocalDate now = LocalDate.now();
            txtStart.setText(now.withDayOfMonth(1).toString());
            txtEnd.setText(now.plusMonths(2).withDayOfMonth(now.plusMonths(2).lengthOfMonth()).toString());
        }

        JPanel actions = new JPanel(new MigLayout("insets 0", "[grow][pref!]8[pref!]", "[]"));
        actions.setOpaque(false);
        JButton btnCancel = new JButton("Batal");
        btnCancel.setIcon(SvgIconUtil.navy("cancel.svg", 14));
        btnCancel.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:10");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        JButton btnSave = new JButton("Simpan");
        btnSave.setIcon(SvgIconUtil.white("save_white.svg", 14));
        btnSave.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:10;borderWidth:0");
        Runnable saveAction = () -> {
            try {
                LocalDate start = parseDateOrNull(txtStart.getText());
                LocalDate end = parseDateOrNull(txtEnd.getText());
                EvaluationPeriod result = existing == null
                        ? ServiceRegistry.getInstance().getEvaluationService().createPeriod(
                                txtCode.getText(), txtName.getText(), start, end)
                        : ServiceRegistry.getInstance().getEvaluationService().updatePeriod(
                                existing.id(), txtCode.getText(), txtName.getText(), start, end);
                ModalDialog.closeAllModal();
                AlertUtils.toastSuccess(this, "Periode " + result.periodCode() + " berhasil disimpan.");
                if (onSaved != null) {
                    onSaved.accept(result);
                }
            } catch (ValidationException ex) {
                AlertUtils.toastError(this, ex.getMessage());
            }
        };
        btnSave.addActionListener(e -> saveAction.run());
        FormInputUtil.bindEnterKey(saveAction, txtCode, txtName, txtStart, txtEnd);

        actions.add(new JLabel(), "growx");
        actions.add(btnCancel);
        actions.add(btnSave);
        add(actions, "span 2, growx");

        FormInputUtil.configureFocusOrder(this, txtCode, txtName, txtStart, txtEnd, btnSave, btnCancel);
    }

    private static LocalDate parseDateOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (Exception ex) {
            throw new ValidationException("Format tanggal harus YYYY-MM-DD (contoh: 2026-10-01).");
        }
    }

    private static JLabel bold(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(ThemePalette.TEXT_PRIMARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return l;
    }
}
