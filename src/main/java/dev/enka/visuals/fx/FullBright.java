package dev.enka.visuals.fx;

import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Full Bright: поднимает яркость (gamma) выше ползунка ванили. Значение пишется прямо в поле опции,
 * минуя проверку диапазона; при выключении модуля и при выходе из игры возвращается исходное.
 */
public final class FullBright {
    private static Field valueField;
    private static Object saved;
    private static boolean applied;

    private FullBright() {
    }

    private static Field field(SimpleOption<?> opt) {
        if (valueField != null) return valueField;
        // у SimpleOption одно нефинальное поле типа Object - текущее значение (defaultValue финальное)
        for (Field f : SimpleOption.class.getDeclaredFields()) {
            int mod = f.getModifiers();
            if (f.getType() == Object.class && !Modifier.isStatic(mod) && !Modifier.isFinal(mod)) {
                f.setAccessible(true);
                valueField = f;
                break;
            }
        }
        return valueField;
    }

    public static void tick(MinecraftClient mc) {
        try {
            SimpleOption<Double> gamma = mc.options.getGamma();
            Field f = field(gamma);
            if (f == null) return;
            if (ModuleManager.on("fullbright")) {
                if (!applied) {
                    saved = f.get(gamma);
                    applied = true;
                }
                double v = ModuleManager.get("fullbright").num("level") / 100.0 * 15.0;
                f.set(gamma, Math.max(1.0, v));
            } else {
                restore(mc);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void restore(MinecraftClient mc) {
        if (!applied) return;
        try {
            SimpleOption<Double> gamma = mc.options.getGamma();
            Field f = field(gamma);
            if (f != null) f.set(gamma, saved instanceof Double ? saved : 0.5);
        } catch (Throwable ignored) {
        }
        applied = false;
    }
}
