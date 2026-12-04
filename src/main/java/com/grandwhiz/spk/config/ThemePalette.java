package com.grandwhiz.spk.config;

import java.awt.Color;

/**
 * Palet warna resmi Putih-Biru Navy (maksimal 3 keluarga warna, tanpa warna pelangi/merah/emas/hijau)
 * dengan rasio kontras memenuhi WCAG 2.2 Level AA.
 */
public final class ThemePalette {

    // Keluarga Warna 1: Putih & Netral Permukaan
    public static final Color CANVAS = Color.decode("#F4F6F9");
    public static final Color SURFACE = Color.decode("#FFFFFF");
    public static final Color SURFACE_SUBTLE = Color.decode("#F8FAFC");
    public static final Color SURFACE_NEUTRAL = Color.decode("#F1F5F9");
    public static final Color BORDER = Color.decode("#E2E8F0");
    public static final Color BORDER_STRONG = Color.decode("#CBD5E1");
    public static final Color BORDER_PRIORITY = Color.decode("#64748B");

    public static final Color TEXT_PRIMARY = Color.decode("#0F172A");
    public static final Color TEXT_SECONDARY = Color.decode("#475569");
    public static final Color TEXT_MUTED = Color.decode("#64748B");

    // Keluarga Warna 2: Biru Navy Utama (Brand Existing Grand Whiz)
    public static final Color ACCENT_NAVY = Color.decode("#01305C");
    public static final Color SECONDARY_NAVY = Color.decode("#01274A");
    public static final Color DARK_NAVY_TEXT = Color.decode("#01305C");

    // Keluarga Warna 3: Biru Sekunder & Tint Biru Lembut
    public static final Color BLUE_INTERACTIVE = Color.decode("#1D4ED8");
    public static final Color BLUE_MID = Color.decode("#2563EB");
    public static final Color BLUE_SOFT_BG = Color.decode("#DBEAFE");
    public static final Color BLUE_SUBTLE_BG = Color.decode("#EFF6FF");
    public static final Color BLUE_PRIORITY = Color.decode("#64748B");

    private ThemePalette() {
    }
}
