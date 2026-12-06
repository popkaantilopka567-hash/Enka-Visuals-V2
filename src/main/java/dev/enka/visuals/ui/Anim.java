package dev.enka.visuals.ui;

import dev.enka.visuals.module.ModuleManager;

public final class Anim {
    private Anim() {
    }

    /** Экспоненциальное приближение к цели. Если анимации выключены в Utilities - мгновенно. */
    public static float step(float cur, float target, float rate, float dt) {
        if (!ModuleManager.on("animations")) return target;
        float k = 1f - (float) Math.exp(-rate * ModuleManager.ANIM_SPEED.v * dt);
        float r = cur + (target - cur) * k;
        return Math.abs(target - r) < 0.0005f ? target : r;
    }

    public static float clamp01(float t) {
        return Math.max(0f, Math.min(1f, t));
    }

    public static float easeOut(float t) {
        t = clamp01(t);
        float u = 1f - t;
        return 1f - u * u * u;
    }

    /** Таймер кадров: dt в секундах, ограничен сверху. */
    public static final class Clock {
        private long last = System.nanoTime();

        public float dt() {
            long n = System.nanoTime();
            float d = (n - last) / 1_000_000_000f;
            last = n;
            return Math.min(Math.max(d, 0f), 0.05f);
        }
    }
}
