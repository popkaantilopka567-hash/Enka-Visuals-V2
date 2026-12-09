package dev.enka.visuals.fx;

import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.MinecraftClient;

/** Aspect Ratio: растянутое изображение мира и руки (как 4:3 stretched). Видимость не увеличивает, а сужает. */
public final class AspectRatio {
    private static final float[] TARGETS = {0f, 4f / 3f, 5f / 4f, 16f / 10f, 0f};

    private AspectRatio() {
    }

    /** Множитель горизонтального масштаба проекции (1 - без изменений). */
    public static float factor() {
        if (!ModuleManager.on("aspect")) return 1f;
        Module m = ModuleManager.get("aspect");
        int mode = m.mode("ratio");
        if (mode == 4) return m.num("stretch");
        float target = TARGETS[Math.min(mode, TARGETS.length - 1)];
        if (target <= 0f) return 1f;
        var w = MinecraftClient.getInstance().getWindow();
        float cur = w.getFramebufferWidth() / (float) Math.max(1, w.getFramebufferHeight());
        return Math.max(0.5f, Math.min(2.0f, cur / target));
    }
}
