package dev.enka.visuals.effects;

import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Кастомные анимации рук от первого лица: положение (XYZ) и стиль замаха поверх ванильного. Чисто визуально. */
public final class HandAnim {
    /** Последний прогресс замаха, который передал рендерер руки (0 - нет замаха). */
    public static float swing;

    private HandAnim() {
    }

    public static void apply(MatrixStack m) {
        if (!ModuleManager.on("handanim")) return;
        Module mod = ModuleManager.get("handanim");
        m.translate(mod.num("x"), mod.num("y"), mod.num("z"));

        float p = swing;
        if (!(p > 0f && p < 1f)) return;
        float k = mod.num("intensity");
        float s = (float) Math.sin(Math.PI * p);
        float q = (float) Math.sqrt(s);
        switch (mod.mode("style")) {
            case 1 -> { // Smooth: мягкая дуга
                m.translate(0f, -0.06f * s * k, -0.18f * s * k);
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-14f * s * k));
            }
            case 2 -> { // Slash: поперечный взмах
                m.translate((0.30f - 0.60f * p) * k * q, 0f, -0.08f * s * k);
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((26f - 52f * p) * k * q));
            }
            case 3 -> { // Punch: выпад вперёд
                m.translate(0f, 0.02f * s * k, -0.55f * s * k);
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(6f * s * k));
            }
            case 4 -> { // Chop: рубящий сверху вниз
                m.translate(0f, -0.10f * s * k, -0.12f * s * k);
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-42f * s * k));
            }
            case 5 -> { // Whip: хлёсткий поворот
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(28f * (float) Math.sin(2.0 * Math.PI * p) * k));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(16f * s * k));
            }
            default -> {
            }
        }
    }
}
