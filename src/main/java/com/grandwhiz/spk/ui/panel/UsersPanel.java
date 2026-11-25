package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.MessageModal;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.ResetPasswordDialog;
import com.grandwhiz.spk.ui.dialog.UserDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.AppException;
import java.awt.Color;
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
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Manajemen akun pengguna khusus peran ADMIN (F1, FR-01, FR-02).
 */
public class UsersPanel extends BaseForm {

    private static final DateTimeFormatter CREATED_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

    private List<User> users = new ArrayList<>();
    private DefaultTableModel tableModel;
    private JTable tblUsers;

    public UsersPanel() {
        init();
        AppEventBus.subscribe(EventType.USERS_UPDATED, e -> loadData());
    }

    @Override
    public void formOpen() {
        super.formOpen();
        loadData();
    }

    private void init() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]12[]12[grow,fill]"));

        add(new PageHeaderPanel("user.svg", "Manajemen Akun Pengguna", "OTHER > Manajemen User"));

        JPanel toolbarCard = new JPanel(new MigLayout("insets 10 14 10 14, gapx 8", "[][][][]push", "[]"));
        toolbarCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JButton btnAdd = new JButton("Tambah User", SvgIconUtil.icon("add_white.svg", 0.8f));
        btnAdd.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnAdd.addActionListener(e -> UserDialog.showDialog(null, this::loadData));

        JButton btnEdit = new JButton("Ubah", SvgIconUtil.icon("edit.svg", 0.4f));
        btnEdit.addActionListener(e -> editSelected());

        JButton btnResetPass = new JButton("Reset Password", SvgIconUtil.icon("password.svg", 0.4f));
        btnResetPass.addActionListener(e -> resetPasswordSelected());

        JButton btnToggle = new JButton("Aktif / Nonaktifkan", SvgIconUtil.icon("reset.svg", 0.4f));
        btnToggle.addActionListener(e -> toggleActiveSelected());

        toolbarCard.add(btnAdd, "h 34!");
        toolbarCard.add(btnEdit, "h 34!");
        toolbarCard.add(btnResetPass, "h 34!");
        toolbarCard.add(btnToggle, "h 34!");

        JPanel tableCard = new JPanel(new MigLayout("fill, insets 14", "[grow,fill]", "[grow,fill]"));
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        tableModel = new DefaultTableModel(new Object[]{"Username", "Nama Lengkap", "Peran", "Status", "Dibuat"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblUsers = new JTable(tableModel);
        tblUsers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblUsers.getTableHeader().setReorderingAllowed(false);
        tblUsers.setRowHeight(36);
        tblUsers.putClientProperty(FlatClientProperties.STYLE, "showHorizontalLines:true;intercellSpacing:0,1");

        TableStyleUtil.setColumnWidths(tblUsers, new int[]{2, 3, 4}, new int[]{115, 115, 150});
        TableStyleUtil.setHeaderAlignment(tblUsers, new int[]{2, 3}, new int[]{JLabel.CENTER, JLabel.CENTER}, JLabel.LEFT);
        tblUsers.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        tblUsers.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());

        JScrollPane scroll = new JScrollPane(tblUsers);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        tableCard.add(scroll, "grow");

        add(toolbarCard);
        add(tableCard, "grow");
    }

    private void loadData() {
        try {
            users = ServiceRegistry.get().userService().listAllUsers();
            tableModel.setRowCount(0);
            for (User u : users) {
                tableModel.addRow(new Object[]{
                        u.getUsername(),
                        u.getFullName(),
                        u.getRole().getCode(),
                        u.isActive() ? "Aktif" : "Nonaktif",
                        u.getCreatedAt() != null ? CREATED_FORMAT.format(u.getCreatedAt()) : "-"
                });
            }
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void editSelected() {
        int row = tblUsers.getSelectedRow();
        if (row < 0) {
            Toast.show(this, Toast.Type.INFO, "Pilih akun pengguna terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        UserDialog.showDialog(users.get(row), this::loadData);
    }

    private void resetPasswordSelected() {
        int row = tblUsers.getSelectedRow();
        if (row < 0) {
            Toast.show(this, Toast.Type.INFO, "Pilih akun pengguna terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        ResetPasswordDialog.showDialog(users.get(row));
    }

    private void toggleActiveSelected() {
        int row = tblUsers.getSelectedRow();
        if (row < 0) {
            Toast.show(this, Toast.Type.INFO, "Pilih akun pengguna terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        User selected = users.get(row);
        boolean nextActive = !selected.isActive();
        String verb = nextActive ? "mengaktifkan" : "menonaktifkan";

        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new MessageModal(
                        MessageModal.Type.WARNING,
                        "Yakin ingin " + verb + " akun '" + selected.getUsername() + "'?",
                        "Konfirmasi Status Akun",
                        ModalBorder.YES_NO_OPTION,
                        (controller, action) -> {
                            if (action == ModalBorder.YES_OPTION) {
                                try {
                                    ServiceRegistry.get().userService().setUserActive(selected.getId(), nextActive);
                                    loadData();
                                    Toast.show(UsersPanel.this, Toast.Type.SUCCESS,
                                            "Status akun pengguna diperbarui.", AlertUtils.getOptionAlert());
                                } catch (AppException ex) {
                                    Toast.show(UsersPanel.this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
                                }
                            }
                        }),
                option);
    }
}
