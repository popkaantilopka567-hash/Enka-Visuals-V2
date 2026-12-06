package dev.enka.visuals.module;

import java.util.ArrayList;
import java.util.List;

public final class Module {
    public enum Category {
        VISUALS("Visuals"), HUD("HUD"), UTILITIES("Utilities");

        public final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public final String id;
    public final String name;
    public final String desc;
    public final Category category;
    public final boolean toggleable;
    public boolean enabled;
    private final boolean defEnabled;
    public final List<Setting> settings = new ArrayList<>();

    /** Анимации карточки в меню. */
    public float hoverAnim, toggleAnim;

    public Module(String id, String name, String desc, Category category, boolean toggleable, boolean enabled) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.category = category;
        this.toggleable = toggleable;
        this.enabled = enabled;
        this.defEnabled = enabled;
        this.toggleAnim = (enabled || !toggleable) ? 1f : 0f;
    }

    /** Вернуть включённость и все настройки к значениям по умолчанию. */
    public void reset() {
        enabled = defEnabled;
        for (Setting s : settings) s.reset();
    }

    public Module add(Setting s) {
        settings.add(s);
        return this;
    }

    public Setting get(String sid) {
        for (Setting s : settings) if (s.id.equals(sid)) return s;
        throw new IllegalArgumentException("No setting " + sid + " in module " + id);
    }

    public boolean bool(String sid) {
        return get(sid).b;
    }

    public float num(String sid) {
        return get(sid).v;
    }

    public int mode(String sid) {
        return get(sid).mode;
    }
}
