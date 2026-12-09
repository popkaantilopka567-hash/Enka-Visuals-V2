package dev.enka.visuals.fx;

import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;

/** Time Changer: визуальное время суток только у себя на клиенте. */
public final class TimeChanger {
    private static final long[] PRESETS = {1000L, 6000L, 12600L, 18000L, 23200L};

    private TimeChanger() {
    }

    public static long time(long vanilla) {
        if (!ModuleManager.on("timechanger")) return vanilla;
        Module m = ModuleManager.get("timechanger");
        int mode = m.mode("time");
        long t = mode < PRESETS.length ? PRESETS[mode] : (long) (m.num("custom") * 1000f);
        return vanilla - Math.floorMod(vanilla, 24000L) + t;
    }
}
