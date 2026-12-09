package dev.enka.visuals.fx;

import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.fog.FogData;
import org.joml.Vector4f;

/**
 * Настоящий туман в мире (через FogData ванильного рендерера, с глубиной), а не наложение на экран.
 * Legit: туман можно только сгустить и подкрасить. Дальность видимости никогда не увеличивается,
 * значения берутся как min(ванильное, своё).
 */
public final class CustomFog {
    private static final int[] COLORS = {-1, 0xDCE3EA, 0xB48AC8, 0xC1273F, 0x7FE0C8, -2};
    private static float smoothStart = -1f, smoothEnd = -1f;

    private CustomFog() {
    }

    private static boolean active() {
        if (!ModuleManager.on("customfog")) return false;
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        // под водой и в лаве остаётся ванильный туман
        return p != null && !p.isSubmergedInWater() && !p.isInLava();
    }

    /** Вызывается из миксина после того, как ванильный атмосферный туман посчитал свои расстояния. */
    public static void apply(FogData data, float viewDistance) {
        if (!active()) {
            smoothStart = smoothEnd = -1f;
            return;
        }
        Module m = ModuleManager.get("customfog");
        float ref = data.renderDistanceEnd > 1f ? data.renderDistanceEnd : viewDistance;
        float density = m.num("density") / 100f;
        float end = Math.max(12f, ref * (1f - 0.85f * density));
        float start = end * (m.num("start") / 100f);

        // плавное включение/изменение, чтобы туман не "щёлкал"
        if (smoothEnd < 0f) {
            smoothStart = data.environmentalStart;
            smoothEnd = data.environmentalEnd;
        }
        smoothStart += (start - smoothStart) * 0.08f;
        smoothEnd += (end - smoothEnd) * 0.08f;

        data.environmentalStart = Math.min(data.environmentalStart, smoothStart);
        data.environmentalEnd = Math.min(data.environmentalEnd, smoothEnd);
        if (m.bool("sky")) {
            data.skyEnd = Math.min(data.skyEnd, smoothEnd);
            data.cloudEnd = Math.min(data.cloudEnd, smoothEnd);
        }
    }

    /** Цвет тумана: смешивается с ванильным на величину Tint. */
    public static Vector4f color(Vector4f c) {
        if (!active() || c == null) return c;
        Module m = ModuleManager.get("customfog");
        int rgb = COLORS[Math.min(m.mode("color"), COLORS.length - 1)];
        if (rgb == -2) return c; // Vanilla: только плотность
        if (rgb == -1) rgb = Theme.accent();
        float t = m.num("tint") / 100f;
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        return new Vector4f(c.x + (r - c.x) * t, c.y + (g - c.y) * t, c.z + (b - c.z) * t, c.w);
    }
}
