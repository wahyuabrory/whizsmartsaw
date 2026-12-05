package com.grandwhiz.spk.ui.component;

import com.grandwhiz.spk.config.ThemePalette;
import java.awt.Color;
import java.awt.Component;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Helper notifikasi toast dan modal konfirmasi berbasis palet ketat Putih-Biru.
 */
public final class AlertUtils {

    private AlertUtils() {
    }

    public static void toastSuccess(Component parent, String message) {
        Toast.show(parent, Toast.Type.INFO, message);
    }

    public static void toastInfo(Component parent, String message) {
        Toast.show(parent, Toast.Type.INFO, message);
    }

    public static void toastWarning(Component parent, String message) {
        Toast.show(parent, Toast.Type.INFO, "Perhatian: " + message);
    }

    public static void toastError(Component parent, String message) {
        showErrorModal(parent, "Validasi Sistem", message);
    }

    public static void showErrorModal(Component parent, String title, String message) {
        MessageModal modal = new MessageModal(
                MessageModal.Type.ERROR,
                message,
                title,
                ModalBorder.OK_OPTION,
                null);
        ModalDialog.showModal(parent, modal, defaultOption());
    }

    public static void showWarningModal(Component parent, String title, String message) {
        MessageModal modal = new MessageModal(
                MessageModal.Type.WARNING,
                message,
                title,
                ModalBorder.OK_OPTION,
                null);
        ModalDialog.showModal(parent, modal, defaultOption());
    }

    public static void confirmDanger(Component parent, String title, String message, Runnable onConfirm) {
        MessageModal modal = new MessageModal(
                MessageModal.Type.WARNING,
                message,
                title,
                ModalBorder.YES_NO_OPTION,
                (controller, action) -> {
                    if (action == ModalBorder.YES_OPTION) {
                        onConfirm.run();
                    }
                });
        ModalDialog.showModal(parent, modal, defaultOption());
    }

    public static Option defaultOption() {
        Option opt = ModalDialog.getDefaultOption();
        opt.getBorderOption()
                .setRound(16)
                .setBorderWidth(1)
                .setBorderColor(ThemePalette.BORDER_STRONG);
        opt.setBackground(ThemePalette.TEXT_PRIMARY);
        return opt;
    }
}
