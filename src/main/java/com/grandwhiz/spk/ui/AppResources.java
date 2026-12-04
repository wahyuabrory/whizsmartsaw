package com.grandwhiz.spk.ui;

/**
 * Konstanta jalur resource UI pada classpath.
 * Catatan: FlatSVGIcon membaca jalur ClassLoader tanpa tanda '/' di awal.
 */
public final class AppResources {

    public static final String ICON_BASE = "icons/";
    public static final String IMAGE_BASE = "/images/";
    public static final String FONT_BASE = "/fonts/";

    public static final String IMG_LOGO = IMAGE_BASE + "Logo.png";
    public static final String IMG_LOGO_WHITE = IMAGE_BASE + "Logo_White.png";
    public static final String FONT_POPPINS_REGULAR = FONT_BASE + "Poppins-Regular.ttf";
    public static final String FONT_POPPINS_BOLD = FONT_BASE + "Poppins-Bold.ttf";

    private AppResources() {
    }
}
