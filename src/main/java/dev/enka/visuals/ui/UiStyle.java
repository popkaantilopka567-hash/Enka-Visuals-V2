package dev.enka.visuals.ui;

import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Стиль Enka для ванильных экранов (настройки, выбор мира, мультиплеер...): кнопки-"пилюли", слайдеры,
 * панели списков и фон. Вызывается из миксинов; координаты - обычные GUI-координаты экрана.
 */
public final class UiStyle {
    private static final Map<ClickableWidget, float[]> HOVER = new WeakHashMap<>();
    private static long lastNs = System.nanoTime();
    /** DrawContext последней нарисованной кнопки - для подписи (drawLabel получает только поток текста). */
    public static DrawContext pendingCtx;

    private UiStyle() {
    }

    private static boolean opt(String id) {
        return ModuleManager.on("menustyle") && ModuleManager.get("menustyle").bool(id);
    }

    public static boolean title() {
        return opt("title");
    }

    public static boolean widgets() {
        return opt("widgets");
    }

    public static boolean background() {
        return opt("background");
    }

    private static float hover(ClickableWidget w, boolean on) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;
        float[] v = HOVER.computeIfAbsent(w, k -> new float[1]);
        v[0] = Anim.step(v[0], on ? 1f : 0f, 16f, Math.max(dt, 0.016f));
        return v[0];
    }

    public static void button(DrawContext ctx, ClickableWidget w) {
        float x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
        boolean active = w.active;
        float h = hover(w, active && w.isSelected());
        float r = Math.min(bh / 2f, 10f);
        if (h > 0.01f) Draw.glow(ctx, x, y, bw, bh, r, Theme.accent(), 6f, 0.5f * h);
        int fill = active ? Theme.argb(0xFFFFFF, 0.08f + 0.08f * h) : Theme.argb(0xFFFFFF, 0.03f);
        Draw.rrect(ctx, x, y, bw, bh, r, Theme.argb(Theme.BG, 0.55f));
        Draw.rrect(ctx, x, y, bw, bh, r, fill);
        Draw.rrectOutline(ctx, x, y, bw, bh, r, active
                ? Theme.lerp(Theme.argb(0xFFFFFF, 0.14f), Theme.argb(Theme.accent(), 0.9f), h)
                : Theme.argb(0xFFFFFF, 0.06f));
        pendingCtx = ctx;
    }

    public static void label(DrawContext ctx, ClickableWidget w) {
        String s = w.getMessage().getString();
        if (s.isEmpty()) return;
        float x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
        float size = Math.min(9.5f, bh * 0.5f);
        float tw = Fonts.width(s, size);
        if (tw > bw - 10f) size *= (bw - 10f) / tw;
        int col = w.active ? Theme.opaque(Theme.FG) : Theme.argb(Theme.GREY, 0.4f);
        Fonts.drawCentered(ctx, s, x + bw / 2f, y + (bh - Fonts.cap(size)) / 2f, size, col);
    }

    public static void slider(DrawContext ctx, ClickableWidget w, double value) {
        float x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
        boolean active = w.active;
        float h = hover(w, active && w.isSelected());
        float r = Math.min(bh / 2f, 10f);
        float v = (float) Math.max(0.0, Math.min(1.0, value));
        if (h > 0.01f) Draw.glow(ctx, x, y, bw, bh, r, Theme.accent(), 6f, 0.5f * h);
        Draw.rrect(ctx, x, y, bw, bh, r, Theme.argb(Theme.BG, 0.55f));
        Draw.rrect(ctx, x, y, bw, bh, r, Theme.argb(0xFFFFFF, 0.07f + 0.05f * h));
        // заполненная часть акцентом
        float knob = bh - 6f;
        float kx = x + 3f + (bw - 6f - knob) * v;
        float fw = kx + knob - x - 0f;
        if (fw > 2f) Draw.rrect(ctx, x, y, Math.min(bw, fw + 3f), bh, r, Theme.argb(Theme.accent(), active ? 0.55f + 0.2f * h : 0.25f));
        Draw.rrectOutline(ctx, x, y, bw, bh, r, Theme.lerp(Theme.argb(0xFFFFFF, 0.14f), Theme.argb(Theme.accent(), 0.9f), h));
        Draw.circle(ctx, kx + knob / 2f, y + bh / 2f, knob / 2f, Theme.opaque(Theme.FG));
        label(ctx, w);
    }

    /** Фон списка (настройки, миры, серверы): тёмная стеклянная панель вместо ванильной текстуры. */
    public static void listBackground(DrawContext ctx, ClickableWidget w) {
        Draw.rect(ctx, w.getX(), w.getY(), w.getWidth(), w.getHeight(), Theme.argb(Theme.BG, 0.55f));
    }

    public static void separators(DrawContext ctx, ClickableWidget w) {
        int line = Theme.argb(0xFFFFFF, 0.10f);
        Draw.rect(ctx, w.getX(), w.getY() - 1f, w.getWidth(), 1f, line);
        Draw.rect(ctx, w.getX(), w.getY() + w.getHeight(), w.getWidth(), 1f, line);
    }
}
