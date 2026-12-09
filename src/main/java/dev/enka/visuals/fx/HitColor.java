package dev.enka.visuals.fx;

import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.ui.Theme;

/** Hit Color: свой цвет подсветки сущностей при получении урона (вместо ванильного красного). */
public final class HitColor {
    /** Ванильный цвет: 0xB2FF0000. */
    public static final int VANILLA = 0xB2FF0000;
    private static final int[] COLORS = {-1, 0xFFFFFF, 0xFF4D6D, 0x7FE0C8, 0xB48AC8};

    private static HitColorTarget target;
    private static int current = VANILLA;

    private HitColor() {
    }

    public static void register(HitColorTarget t) {
        target = t;
        current = VANILLA;
    }

    public static void tick() {
        if (target == null) return;
        int want = VANILLA;
        if (ModuleManager.on("hitcolor")) {
            Module m = ModuleManager.get("hitcolor");
            int rgb = COLORS[Math.min(m.mode("color"), COLORS.length - 1)];
            if (rgb == -1) rgb = Theme.accent();
            want = Theme.argb(rgb, m.num("opacity") / 100f);
        }
        if (want != current) {
            current = want;
            try {
                target.enka$recolor(want);
            } catch (Throwable ignored) {
            }
        }
    }
}
