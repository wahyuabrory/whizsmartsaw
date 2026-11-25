package com.grandwhiz.spk.ui.panel;

/**
 * Halaman Manajemen Pengguna (placeholder Fase 0.5).
 */
public class UsersPanel extends PlaceholderFeaturePanel {

    public UsersPanel() {
        super(
                "user.svg",
                "Manajemen Akun Pengguna",
                "OTHER > Manajemen User",
                "Halaman ini khusus ADMIN untuk menambah akun, mengatur peran (ADMIN / MANAJER), "
                        + "mereset kata sandi (BCrypt), serta menonaktifkan akun tanpa merusak "
                        + "integritas riwayat periode evaluasi.");
    }
}
