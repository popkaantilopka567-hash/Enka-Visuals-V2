package dev.enka.visuals.ui;

import dev.enka.visuals.module.ModuleManager;

/** Палитра Enka: фон #16080A, текст #F9F3E8, акцент #EBCCB2 (акцент можно сменить пресетом). */
public final class Theme {
    public static final int BG = 0x16080A;
    public static final int FG = 0xF9F3E8;
    public static final int DANGER = 0xE0675F;

    public static final String[] PRESET_NAMES = {"Sand", "Rose", "Mint", "Ice", "Lilac"};
    public static final int[] PRESETS = {0xEBCCB2, 0xE8A9A9, 0xB5E0C4, 0xB4D4EE, 0xCDB7EE};

    private Theme() {
    }

    /** Текущий акцент (RGB без альфы). */
    public static int accent() {
        return PRESETS[ModuleManager.ACCENT_PRESET.mode];
    }

    /** RGB + альфа 0..1 -> ARGB. */
    public static int argb(int rgb, float a) {
        int al = Math.max(0, Math.min(255, Math.round(a * 255f)));
        return (al << 24) | (rgb & 0xFFFFFF);
    }

    public static int opaque(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    /** Смешивание двух ARGB-цветов (включая альфу). */
    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (int) (((a >>> 24) & 0xFF) + (((b >>> 24) & 0xFF) - ((a >>> 24) & 0xFF)) * t);
        int ar = (int) (((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int ag = (int) (((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int ab = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (aa << 24) | (ar << 16) | (ag << 8) | ab;
    }

    /** Смесь фона и текста: 0 = фон, 1 = текст. Непрозрачный цвет. */
    public static int tone(float t) {
        return lerp(opaque(BG), opaque(FG), t);
    }

    public static int surface() {
        return tone(0.045f);
    }

    public static int surfaceHover() {
        return tone(0.085f);
    }

    public static int surfaceHigh() {
        return tone(0.14f);
    }

    public static int border() {
        return tone(0.10f);
    }

    public static int dim() {
        return tone(0.34f);
    }

    public static int muted() {
        return tone(0.58f);
    }
}
