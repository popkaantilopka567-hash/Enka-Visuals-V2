package dev.enka.visuals.hud;

import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.ui.Anim;
import dev.enka.visuals.ui.Draw;
import dev.enka.visuals.ui.Fonts;
import dev.enka.visuals.ui.Theme;
import dev.enka.visuals.util.Compat;
import dev.enka.visuals.util.Config;
import dev.enka.visuals.util.Input;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Редактор позиций HUD: виджеты перетаскиваются мышью, позиция хранится долями экрана. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private final Anim.Clock clock = new Anim.Clock();
    private float open;
    private Widget drag;
    private float dragDX, dragDY;
    private boolean prevDown = true;
    private float resetHover, doneHover;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Edit HUD"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        Config.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float dt = clock.dt();
        ModuleManager.stepAnims();
        open = Anim.step(open, 1f, 10f, dt);

        float gs = (float) mc.getWindow().getScaleFactor();
        float fbW = mc.getWindow().getFramebufferWidth();
        float fbH = mc.getWindow().getFramebufferHeight();
        float mx = mouseX * gs, my = mouseY * gs;
        float kk = Math.max(0.75f, fbH / 1080f);
        float scale = HudRenderer.scale(fbH);
        float margin = 16f * scale;

        float savedAlpha = Draw.alpha;
        Draw.alpha = 1f;

        // затемнение
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);
        Draw.rect(ctx, 0, 0, fbW, fbH, Theme.argb(Theme.BG, 0.50f * Anim.easeOut(open)));
        ctx.getMatrices().popMatrix();

        // сами виджеты (в режиме редактирования рисуются с примерами содержимого)
        HudRenderer.frameAll(ctx, true, dt);

        boolean down = Input.mouse(0);
        boolean pressed = down && !prevDown;

        // кнопки внизу
        float bw = 130f * kk, bh = 38f * kk, gap = 14f * kk;
        float by = fbH - 90f * kk;
        float bx1 = fbW / 2f - bw - gap / 2f, bx2 = fbW / 2f + gap / 2f;
        boolean overReset = in(mx, my, bx1, by, bw, bh);
        boolean overDone = in(mx, my, bx2, by, bw, bh);
        resetHover = Anim.step(resetHover, overReset ? 1f : 0f, 16f, dt);
        doneHover = Anim.step(doneHover, overDone ? 1f : 0f, 16f, dt);

        if (pressed) {
            if (overDone) {
                Compat.uiClick(1.0f);
                close();
                Draw.alpha = savedAlpha;
                prevDown = down;
                return;
            } else if (overReset) {
                Compat.uiClick(0.8f);
                for (Widget w : HudRenderer.widgets()) w.resetPosition();
            } else {
                for (int i = HudRenderer.widgets().size() - 1; i >= 0; i--) {
                    Widget w = HudRenderer.widgets().get(i);
                    if (w.module.enabled && in(mx, my, w.boxX, w.boxY, w.boxW, w.boxH)) {
                        drag = w;
                        dragDX = mx - w.boxX;
                        dragDY = my - w.boxY;
                        Compat.uiClick(1.3f);
                        break;
                    }
                }
            }
        }
        if (!down) drag = null;
        if (drag != null) {
            float freeW = Math.max(1f, fbW - drag.boxW - margin * 2f);
            float freeH = Math.max(1f, fbH - drag.boxH - margin * 2f);
            drag.fx = Math.max(0f, Math.min(1f, (mx - dragDX - margin) / freeW));
            drag.fy = Math.max(0f, Math.min(1f, (my - dragDY - margin) / freeH));
        }
        prevDown = down;

        // обводки, подписи, кнопки (в пикселях кадра)
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);
        for (Widget w : HudRenderer.widgets()) {
            if (!w.module.enabled) continue;
            boolean hot = w == drag || in(mx, my, w.boxX, w.boxY, w.boxW, w.boxH);
            int col = Theme.argb(Theme.accent(), hot ? 0.95f : 0.45f);
            Draw.rrectOutline(ctx, w.boxX - 3, w.boxY - 3, w.boxW + 6, w.boxH + 6, 14f * scale, col);
            float ts = 12f * kk;
            float tw = Fonts.width(w.label, ts);
            float cx = w.boxX - 3, cy = w.boxY - 3 - ts - 12f * kk;
            if (cy < 4) cy = w.boxY + w.boxH + 9f * kk;
            Draw.rrect(ctx, cx, cy, tw + 16f * kk, ts + 10f * kk, 7f * kk, Theme.argb(Theme.BG, 0.9f));
            Fonts.draw(ctx, w.label, cx + 8f * kk, cy + 5f * kk, ts, Theme.opaque(Theme.accent()));
        }

        button(ctx, bx1, by, bw, bh, "Reset", resetHover, false, kk);
        button(ctx, bx2, by, bw, bh, "Done", doneHover, true, kk);
        Fonts.drawCentered(ctx, "Drag widgets to move them", fbW / 2f, by - 30f * kk, 13f * kk, Theme.opaque(Theme.muted()));
        ctx.getMatrices().popMatrix();

        Draw.alpha = savedAlpha;
    }

    private static boolean in(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static void button(DrawContext ctx, float x, float y, float w, float h, String text, float hover, boolean primary, float kk) {
        int base = primary ? Theme.opaque(Theme.accent()) : Theme.surfaceHigh();
        int hi = primary ? Theme.lerp(Theme.opaque(Theme.accent()), 0xFFFFFFFF, 0.25f) : Theme.tone(0.2f);
        Draw.rrect(ctx, x, y, w, h, 12f * kk, Theme.lerp(base, hi, hover));
        int tc = primary ? Theme.opaque(Theme.BG) : Theme.opaque(Theme.FG);
        Fonts.drawCentered(ctx, text, x + w / 2f, y + (h - Fonts.cap(14f * kk)) / 2f, 14f * kk, tc);
    }
}
