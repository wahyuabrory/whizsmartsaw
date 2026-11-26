package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.service.BackupService.BackupResult;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import java.awt.Cursor;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.Toast;

/**
 * Halaman pencadangan basis data SQLite satu klik khusus ADMIN (F7, FR-10).
 */
public class BackupPanel extends BaseForm {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private JLabel lbDbPath;
    private JLabel lbDbSize;
    private JLabel lbLastBackup;
    private JButton btnBackupNow;
    private DefaultTableModel historyModel;

    public BackupPanel() {
        init();
    }

    @Override
    public void formOpen() {
        super.formOpen();
        refreshInfoAndHistory();
    }

    private void init() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]12[]12[grow,fill]"));

        add(new PageHeaderPanel("database.svg", "Backup Basis Data SQLite", "REPORT > Backup Database"));

        JPanel infoCard = new JPanel(new MigLayout("fillx, wrap, insets 18 22 18 22", "[190!][grow,fill]", "[]10[]6[]6[]14[]"));
        infoCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel lbTitle = new JLabel("Informasi & Pencadangan Basis Data Lokal");
        lbTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 15");

        lbDbPath = new JLabel("-");
        lbDbSize = new JLabel("-");
        lbLastBackup = new JLabel("Folder default cadangan: " + AppConfig.getBackupDir().toAbsolutePath().normalize());
        lbLastBackup.setForeground(ThemePalette.TEXT_SECONDARY);

        JPanel actions = new JPanel(new MigLayout("insets 0, gapx 10", "[][]push", "[]"));
        actions.setOpaque(false);

        btnBackupNow = new JButton("Backup Basis Data Sekarang", SvgIconUtil.icon("database.svg", 0.7f));
        btnBackupNow.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 13");
        btnBackupNow.addActionListener(e -> runBackup());

        JButton btnOpenFolder = new JButton("Buka Folder Backup");
        btnOpenFolder.addActionListener(e -> openBackupFolder());

        actions.add(btnBackupNow, "h 36!");
        actions.add(btnOpenFolder, "h 36!");

        infoCard.add(lbTitle, "span 2");
        infoCard.add(boldLabel("Berkas SQLite Aktif:"));
        infoCard.add(lbDbPath);
        infoCard.add(boldLabel("Ukuran Saat Ini:"));
        infoCard.add(lbDbSize);
        infoCard.add(boldLabel("Status Backup:"));
        infoCard.add(lbLastBackup);
        infoCard.add(actions, "span 2, growx");

        JPanel historyCard = new JPanel(new MigLayout("fill, wrap, insets 14", "[grow,fill]", "[]8[grow,fill]"));
        historyCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel lbHistTitle = new JLabel("Daftar Berkas Cadangan di Folder ./backups");
        lbHistTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbHistTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        historyModel = new DefaultTableModel(new Object[]{"Nama Berkas Cadangan", "Ukuran", "Waktu Diubah", "Lokasi Lengkap"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblHistory = new JTable(historyModel);
        tblHistory.getTableHeader().setReorderingAllowed(false);
        tblHistory.setRowHeight(34);
        tblHistory.putClientProperty(FlatClientProperties.STYLE, "showHorizontalLines:true;intercellSpacing:0,1");
        tblHistory.getColumnModel().getColumn(1).setMaxWidth(110);
        tblHistory.getColumnModel().getColumn(2).setMaxWidth(160);

        JScrollPane scroll = new JScrollPane(tblHistory);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        historyCard.add(lbHistTitle);
        historyCard.add(scroll, "grow");

        add(infoCard);
        add(historyCard, "grow");
    }

    private JLabel boldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(ThemePalette.TEXT_SECONDARY);
        label.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return label;
    }

    private void refreshInfoAndHistory() {
        var backupService = ServiceRegistry.get().backupService();
        lbDbPath.setText(backupService.getActiveDatabasePath().toString());
        lbDbSize.setText(formatSize(backupService.getActiveDatabaseSizeBytes()) + " (journal_mode = DELETE / berkas tunggal)");

        historyModel.setRowCount(0);
        Path backupDir = AppConfig.getBackupDir().toAbsolutePath().normalize();
        if (!Files.isDirectory(backupDir)) {
            return;
        }
        try (Stream<Path> stream = Files.list(backupDir)) {
            List<Path> files = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".db"))
                    .sorted(Comparator.comparingLong(this::lastModifiedSafe).reversed())
                    .toList();
            for (Path p : files) {
                historyModel.addRow(new Object[]{
                        p.getFileName().toString(),
                        formatSize(Files.size(p)),
                        TS_FORMAT.format(Files.getLastModifiedTime(p).toInstant()),
                        p.toString()
                });
            }
        } catch (IOException ignored) {
            // Abaikan bila direktori belum dapat dibaca.
        }
    }

    private void runBackup() {
        AppConfig.ensureRuntimeDirectories();
        var backupService = ServiceRegistry.get().backupService();
        Path defaultDir = AppConfig.getBackupDir().toAbsolutePath().normalize();

        JFileChooser chooser = new JFileChooser(defaultDir.toFile());
        chooser.setDialogTitle("Simpan Cadangan Basis Data SQLite");
        chooser.setSelectedFile(defaultDir.resolve(backupService.buildDefaultBackupFileName()).toFile());
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas SQLite (*.db)", "db"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File chosen = chooser.getSelectedFile();
        Path targetPath = chosen.getName().toLowerCase(Locale.ROOT).endsWith(".db")
                ? chosen.toPath()
                : Path.of(chosen.getAbsolutePath() + ".db");

        btnBackupNow.setEnabled(false);
        btnBackupNow.setText("Mencadangkan...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<BackupResult, Void> worker = new SwingWorker<>() {
            @Override
            protected BackupResult doInBackground() {
                return backupService.createBackup(targetPath);
            }

            @Override
            protected void done() {
                btnBackupNow.setEnabled(true);
                btnBackupNow.setText("Backup Basis Data Sekarang");
                setCursor(Cursor.getDefaultCursor());
                try {
                    BackupResult result = get();
                    lbLastBackup.setForeground(ThemePalette.RANK_EXCELLENT_FG);
                    lbLastBackup.setText("Backup sukses (" + formatSize(result.getSizeBytes())
                            + ", PRAGMA integrity_check = OK): " + result.getBackupFile());
                    refreshInfoAndHistory();
                    Toast.show(BackupPanel.this, Toast.Type.SUCCESS,
                            "Backup basis data berhasil dibuat: " + result.getBackupFile().getFileName(),
                            AlertUtils.getOptionAlert());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    Toast.show(BackupPanel.this, Toast.Type.ERROR,
                            cause.getMessage(), AlertUtils.getOptionAlert());
                }
            }
        };
        worker.execute();
    }

    private void openBackupFolder() {
        try {
            AppConfig.ensureRuntimeDirectories();
            Path dir = AppConfig.getBackupDir().toAbsolutePath().normalize();
            Desktop.getDesktop().open(dir.toFile());
        } catch (Exception ex) {
            Toast.show(this, Toast.Type.ERROR, "Gagal membuka folder backup: " + ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private long lastModifiedSafe(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException ex) {
            return 0L;
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024.0) {
            return String.format(Locale.US, "%.1f KB", kb);
        }
        return String.format(Locale.US, "%.2f MB", kb / 1024.0);
    }
}
