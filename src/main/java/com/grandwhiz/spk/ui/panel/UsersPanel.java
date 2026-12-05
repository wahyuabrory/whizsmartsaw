package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.ResetPasswordDialog;
import com.grandwhiz.spk.ui.dialog.UserDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.AppException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Manajemen akun pengguna khusus peran Admin (tanpa menampilkan hash kata sandi).
 */
public class UsersPanel extends BaseForm {

    private static final DateTimeFormatter CREATED_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm").withZone(ZoneId.of("Asia/Jakarta"));

    private List<User> users = new ArrayList<>();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Username", "Nama Lengkap", "Peran", "Status", "Dibuat"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblUsers = new JTable(tableModel);
    private final JLabel lbSummary = new JLabel("Total Data: 0 akun pengguna");

    public UsersPanel() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fill, wrap, insets 14 16 14 16", "[0, grow, fill]", "[pref!]12[pref!]12[0, grow, fill]"));

        add(new PageHeaderPanel("Manajemen Akun Pengguna", "OTHER > Manajemen User", "user.svg"), "growx");

        JPanel toolbar = new JPanel(new MigLayout("fillx, insets 10 14 10 14", "[pref!]8[pref!]8[pref!]8[pref!][0, grow]", "[center]"));
        toolbar.setBackground(ThemePalette.SURFACE);
        toolbar.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        toolbar.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JButton btnAdd = new JButton("Tambah User", SvgIconUtil.white("add_white.svg", 14));
        btnAdd.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:6,14,6,14");
        btnAdd.addActionListener(e -> UserDialog.showDialog(null, this::loadData));

        JButton btnEdit = new JButton("Ubah", SvgIconUtil.navy("edit.svg", 14));
        btnEdit.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:6,14,6,14");
        btnEdit.addActionListener(e -> editSelected());

        JButton btnResetPass = new JButton("Reset Password", SvgIconUtil.navy("password.svg", 14));
        btnResetPass.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:6,14,6,14");
        btnResetPass.addActionListener(e -> resetPasswordSelected());

        JButton btnToggle = new JButton("Aktif / Nonaktifkan", SvgIconUtil.navy("toggle.svg", 14));
        btnToggle.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:6,14,6,14");
        btnToggle.addActionListener(e -> toggleActiveSelected());

        toolbar.add(btnAdd);
        toolbar.add(btnEdit);
        toolbar.add(btnResetPass);
        toolbar.add(btnToggle);
        toolbar.add(new JLabel(), "growx");
        add(toolbar, "growx");

        JPanel tableCard = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[0, grow, fill]10[pref!]"));
        tableCard.setBackground(ThemePalette.SURFACE);
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        tableCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        TableStyleUtil.applyDefaultStyle(tblUsers);
        tblUsers.getColumnModel().getColumn(0).setPreferredWidth(140);
        tblUsers.getColumnModel().getColumn(1).setPreferredWidth(240);
        tblUsers.getColumnModel().getColumn(2).setPreferredWidth(120);
        tblUsers.getColumnModel().getColumn(3).setPreferredWidth(110);
        tblUsers.getColumnModel().getColumn(4).setPreferredWidth(160);
        tblUsers.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        tblUsers.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());
        TableStyleUtil.setColumnAlignment(tblUsers, SwingConstants.CENTER, 4);

        JScrollPane scroll = new JScrollPane(tblUsers);
        TableStyleUtil.styleScrollPane(scroll);
        tableCard.add(scroll, "grow, push");

        JPanel footer = new JPanel(new MigLayout("fillx, insets 8 12 8 12", "[0, grow]", "[center]"));
        footer.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        footer.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true));
        lbSummary.setForeground(ThemePalette.ACCENT_NAVY);
        lbSummary.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        footer.add(lbSummary, "wmin 0, growx");
        tableCard.add(footer, "growx");

        add(tableCard, "grow, push");

        subscribeEvent(EventType.USERS_UPDATED, e -> loadData());
    }

    @Override
    public void formOpen() {
        loadData();
    }

    private void loadData() {
        try {
            users = ServiceRegistry.getInstance().getUserService().listAllUsers();
            tableModel.setRowCount(0);
            int activeCount = 0;
            for (User u : users) {
                if (u.active()) activeCount++;
                tableModel.addRow(new Object[]{
                        u.username(),
                        u.fullName(),
                        u.getRoleLabel(),
                        u.active() ? "Aktif" : "Nonaktif",
                        CREATED_FORMAT.format(u.createdAt())
                });
            }
            lbSummary.setText("Total Data: " + users.size() + " akun pengguna (" + activeCount + " aktif)");
        } catch (AppException ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }

    private User getSelectedUser() {
        int row = tblUsers.getSelectedRow();
        return (row >= 0 && row < users.size()) ? users.get(row) : null;
    }

    private void editSelected() {
        User target = getSelectedUser();
        if (target == null) {
            AlertUtils.toastWarning(this, "Pilih salah satu pengguna pada tabel.");
            return;
        }
        UserDialog.showDialog(target, this::loadData);
    }

    private void resetPasswordSelected() {
        User target = getSelectedUser();
        if (target == null) {
            AlertUtils.toastWarning(this, "Pilih pengguna yang akan direset passwordnya.");
            return;
        }
        ResetPasswordDialog.showDialog(target);
    }

    private void toggleActiveSelected() {
        User target = getSelectedUser();
        if (target == null) {
            AlertUtils.toastWarning(this, "Pilih pengguna yang statusnya akan diubah.");
            return;
        }
        boolean next = !target.active();
        AlertUtils.confirmDanger(
                NavigationManager.getMainFrame(),
                "Konfirmasi Status Pengguna",
                (next ? "Aktifkan" : "Nonaktifkan") + " akun '" + target.username() + "'?",
                () -> {
                    try {
                        ServiceRegistry.getInstance().getUserService().setUserActive(target.id(), next);
                        AlertUtils.toastSuccess(this, "Status pengguna berhasil diperbarui.");
                        loadData();
                    } catch (AppException ex) {
                        AlertUtils.toastError(this, ex.getMessage());
                    }
                });
    }
}
