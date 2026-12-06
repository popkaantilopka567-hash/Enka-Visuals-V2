package dev.enka.visuals.module;

import java.util.Locale;

/** Одна настройка модуля: переключатель, слайдер или выбор из списка. */
public final class Setting {
    public enum Type { BOOL, SLIDER, MODE }

    public final String id;
    public final String name;
    public final Type type;

    public boolean b;
    public float v, min, max, step;
    public int mode;
    public String[] modes;
    private boolean defB;
    private float defV;
    private int defMode;

    /** Анимационные значения для UI (не сохраняются). */
    public float anim, hover;

    private Setting(String id, String name, Type type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public static Setting bool(String id, String name, boolean def) {
        Setting s = new Setting(id, name, Type.BOOL);
        s.b = def;
        s.defB = def;
        s.anim = def ? 1f : 0f;
        return s;
    }

    public static Setting slider(String id, String name, float min, float max, float step, float def) {
        Setting s = new Setting(id, name, Type.SLIDER);
        s.min = min;
        s.max = max;
        s.step = step;
        s.v = def;
        s.defV = def;
        s.anim = (def - min) / (max - min);
        return s;
    }

    public static Setting mode(String id, String name, int def, String... modes) {
        Setting s = new Setting(id, name, Type.MODE);
        s.modes = modes;
        s.mode = def;
        s.defMode = def;
        s.anim = def;
        return s;
    }

    /** Вернуть значение по умолчанию. */
    public void reset() {
        b = defB;
        v = defV;
        mode = defMode;
    }

    public void setNormalized(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float raw = min + t * (max - min);
        if (step > 0) raw = Math.round(raw / step) * step;
        v = Math.max(min, Math.min(max, raw));
    }

    public float normalized() {
        return (v - min) / (max - min);
    }

    public void cycle(int dir) {
        mode = ((mode + dir) % modes.length + modes.length) % modes.length;
    }

    public String valueText() {
        switch (type) {
            case BOOL:
                return b ? "On" : "Off";
            case MODE:
                return modes[mode];
            default:
                if (step >= 1f) return String.valueOf(Math.round(v));
                return String.format(Locale.ROOT, step < 0.1f ? "%.2f" : "%.1f", v);
        }
    }
}
