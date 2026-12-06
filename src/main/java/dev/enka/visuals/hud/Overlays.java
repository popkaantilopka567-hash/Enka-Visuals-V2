package dev.enka.visuals.hud;

import dev.enka.visuals.effects.Effects;
import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.ui.Anim;
import dev.enka.visuals.ui.Draw;
import dev.enka.visuals.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;

/** Прицел и вспышки по краям экрана. */
public final class Overlays {
    private static final Anim.Clock CLOCK = new Anim.Clock();
    private static final Anim.Clock CROSS_CLOCK = new Anim.Clock();
    private static float gap;

    private Overlays() {
    }

    // ------------------------------------------------------------------ прицел

    public static void crosshair(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.options.hudHidden) return;
        Module m = ModuleManager.get("crosshair");

        float gs = (float) mc.getWindow().getScaleFactor();
        float fbW = mc.getWindow().getFramebufferWidth();
        float fbH = mc.getWindow().getFramebufferHeight();
        float u = Math.max(1f, Math.round(fbH / 540f));
        float th = Math.max(1f, Math.round(m.num("thick") * fbH / 1080f * 1.5f));
        float len = m.num("size") * u;

        float target = m.num("gap") * u;
        if (m.bool("dynamic")) {
            var v = p.getVelocity();
            double sp = Math.sqrt(v.x * v.x + v.z * v.z);
            target += (float) Math.min(6.0, sp * 18.0) * u * 0.6f;
            if (p.isSprinting()) target += 2f * u;
            if (!p.isOnGround()) target += 2f * u;
        }
        gap = Anim.step(gap, target, 18f, CROSS_CLOCK.dt());

        int col = m.mode("color") == 0 ? Theme.opaque(Theme.accent()) : 0xFFFFFFFF;
        int shadow = 0xB0000000;
        boolean outline = m.bool("outline");
        int style = m.mode("style");

        float cx = Math.round(fbW / 2f), cy = Math.round(fbH / 2f);
        float g = Math.round(gap);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);
        float saved = Draw.alpha;
        Draw.alpha = 1f;

        if (style == 0 || style == 3) {
            // четыре штриха
            float[][] r = {
                    {cx - th / 2f, cy - g - len, th, len},
                    {cx - th / 2f, cy + g, th, len},
                    {cx - g - len, cy - th / 2f, len, th},
                    {cx + g, cy - th / 2f, len, th}
            };
            if (outline) for (float[] q : r) Draw.rect(ctx, q[0] - 1, q[1] - 1, q[2] + 2, q[3] + 2, shadow);
            for (float[] q : r) Draw.rect(ctx, q[0], q[1], q[2], q[3], col);
        }
        if (style == 1 || style == 3) {
            float d = Math.max(th, 2f);
            if (outline) Draw.rect(ctx, cx - d / 2f - 1, cy - d / 2f - 1, d + 2, d + 2, shadow);
            Draw.rect(ctx, cx - d / 2f, cy - d / 2f, d, d, col);
        }
        if (style == 2) {
            float rad = Math.max(3f, g + len * 0.8f);
            if (outline) Draw.circleOutline(ctx, cx, cy, rad + 1f, shadow);
            Draw.circleOutline(ctx, cx, cy, rad, col);
            if (th >= 2f) Draw.circleOutline(ctx, cx, cy, rad - 1f, col);
        }

        Draw.alpha = saved;
        ctx.getMatrices().popMatrix();
    }

    // ------------------------------------------------------------------ вспышки по краям

    public static void edges(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.options.hudHidden) return;
        float dt = CLOCK.dt();

        float a = 0f;
        Effects.flash = Anim.step(Effects.flash, 0f, 4.5f, dt);
        if (ModuleManager.on("hitflash")) {
            a = Math.max(a, Effects.flash * ModuleManager.get("hitflash").num("intensity") / 100f * 0.6f);
        }
        if (ModuleManager.on("lowhp") && p.isAlive()) {
            float limit = ModuleManager.get("lowhp").num("hearts") * 2f;
            float hp = p.getHealth();
            if (hp <= limit) {
                float pulse = 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * 5.0);
                a = Math.max(a, (1f - hp / limit * 0.7f) * 0.5f * pulse);
            }
        }
        if (a < 0.01f) return;

        float gs = (float) mc.getWindow().getScaleFactor();
        float fbW = mc.getWindow().getFramebufferWidth();
        float fbH = mc.getWindow().getFramebufferHeight();
        float t = fbH * 0.17f;
        int c1 = Theme.argb(Theme.DANGER, a);
        int c0 = Theme.argb(Theme.DANGER, 0f);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);
        float saved = Draw.alpha;
        Draw.alpha = 1f;
        Draw.vgrad(ctx, 0, 0, fbW, t, c1, c0);
        Draw.vgrad(ctx, 0, fbH - t, fbW, t, c0, c1);
        Draw.hgrad(ctx, 0, 0, t, fbH, c1, c0);
        Draw.hgrad(ctx, fbW - t, 0, t, fbH, c0, c1);
        Draw.alpha = saved;
        ctx.getMatrices().popMatrix();
    }
}
