package dev.enka.visuals.ui;

import dev.enka.visuals.render.Pipelines;
import dev.enka.visuals.render.RenderUtil;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

/**
 * Все примитивы интерфейса. Единица измерения - текущая матрица DrawContext. Скруглённые
 * формы строятся из горизонтальных полос (ctx.fill), без шейдеров и текстур, поэтому работают
 * одинаково на любой версии. Общая прозрачность {@link #alpha} умножается на все цвета.
 */
public final class Draw {
    /** Общий множитель прозрачности (для анимации появления). */
    public static float alpha = 1f;

    private Draw() {
    }

    // ---------------------------------------------------------------- цвет

    public static int mul(int argb) {
        if (alpha >= 0.999f) return argb;
        int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0f, alpha));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** Меняет прозрачность готового ARGB-цвета (a: 0..1, умножается на существующую). */
    public static int withAlpha(int argb, float a) {
        int al = Math.round(((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, a)));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    // ---------------------------------------------------------------- базовые формы (SDF-шейдеры, см. RenderUtil)

    public static void rect(DrawContext c, float x, float y, float w, float h, int argb) {
        if (w <= 0 || h <= 0) return;
        RenderUtil.rect(c, x, y, w, h, mul(argb));
    }

    /** Скруглённый прямоугольник. */
    public static void rrect(DrawContext c, float x, float y, float w, float h, float r, int argb) {
        if (w <= 0 || h <= 0) return;
        RenderUtil.roundedRect(c, x, y, w, h, r, mul(argb));
    }

    /** Контур скруглённого прямоугольника толщиной 1. */
    public static void rrectOutline(DrawContext c, float x, float y, float w, float h, float r, int argb) {
        if (w <= 2 || h <= 2) return;
        RenderUtil.outline(c, x, y, w, h, r, 1f, mul(argb));
    }

    public static void circle(DrawContext c, float cx, float cy, float rad, int argb) {
        RenderUtil.circle(c, cx, cy, rad, mul(argb));
    }

    public static void circleOutline(DrawContext c, float cx, float cy, float rad, int argb) {
        RenderUtil.circleOutline(c, cx, cy, rad, 1f, mul(argb));
    }

    /** Мягкое свечение вокруг скруглённого прямоугольника. strength 0..1 - сила. */
    public static void glow(DrawContext c, float x, float y, float w, float h, float r, int rgb, float spread, float strength) {
        RenderUtil.glow(c, x, y, w, h, r, spread, mul(Theme.argb(rgb, strength * 0.55f)));
    }

    /** Круглое мягкое пятно света. */
    public static void blob(DrawContext c, float cx, float cy, float rad, int rgb, float strength) {
        RenderUtil.radialGlow(c, cx, cy, rad, mul(Theme.argb(rgb, strength * 0.22f)));
    }

    /** Вертикальный градиент. */
    public static void vgrad(DrawContext c, float x, float y, float w, float h, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        RenderUtil.verticalGradient(c, x, y, w, h, 0f, mul(top), mul(bottom));
    }

    /** Горизонтальный градиент. */
    public static void hgrad(DrawContext c, float x, float y, float w, float h, int left, int right) {
        if (w <= 0 || h <= 0) return;
        RenderUtil.horizontalGradient(c, x, y, w, h, 0f, mul(left), mul(right));
    }

    public static void line(DrawContext c, float x1, float y1, float x2, float y2, float thickness, int argb) {
        RenderUtil.line(c, x1, y1, x2, y2, thickness, mul(argb));
    }

    // ---------------------------------------------------------------- элементы интерфейса

    /** Переключатель в стиле iOS: 42x26, анимация t 0..1, белая круглая ручка с тенью. */
    public static void toggle(DrawContext c, float x, float y, float t) {
        int off = Theme.argb(Theme.FG, 0.20f);
        int on = Theme.opaque(Theme.accent());
        rrect(c, x, y, 42, 26, 13, Theme.lerp(off, on, t));
        float kx = x + 13 + 16 * t;
        glow(c, kx - 10, y + 4, 20, 20, 10, 0x000000, 5f, 0.9f);
        circle(c, kx, y + 13, 10f, Theme.opaque(Theme.FG));
    }

    /** Три точки "..." в кнопке настроек. */
    public static void dots(DrawContext c, float cx, float cy, int argb) {
        circle(c, cx - 6.5f, cy, 1.6f, argb);
        circle(c, cx, cy, 1.6f, argb);
        circle(c, cx + 6.5f, cy, 1.6f, argb);
    }

    /** Голова игрока (или буква, если скин недоступен). */
    public static void head(DrawContext c, float x, float y, float size, String name) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayNetworkHandler h = mc.getNetworkHandler();
        PlayerListEntry e = (h == null || name == null) ? null : h.getPlayerListEntry(name);
        rrect(c, x - 1, y - 1, size + 2, size + 2, 5, Theme.argb(Theme.FG, 0.10f));
        if (e != null) {
            PlayerSkinDrawer.draw(c, e.getSkinTextures(), Math.round(x), Math.round(y), Math.round(size));
        } else {
            rrect(c, x, y, size, size, 4, Theme.surfaceHigh());
            String ch = (name == null || name.isEmpty()) ? "?" : name.substring(0, 1).toUpperCase();
            Fonts.drawCentered(c, ch, x + size / 2f, y + size / 2f - Fonts.cap(size * 0.55f) / 2f, size * 0.55f, Theme.opaque(Theme.accent()));
        }
    }

    // ---------------------------------------------------------------- иконки (из примитивов)

    private static final Identifier BADGE = Identifier.of("enkavisuals", "textures/gui/badge.png");

    /** Логотип-значок (белый силуэт из textures/gui/badge.png), окрашивается в argb. Края гладкие при любом размере. */
    public static void badge(DrawContext c, float x, float y, float size, int argb) {
        argb = mul(argb);
        if ((argb >>> 24) == 0) return;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(size / 128f, size / 128f);
        c.drawTexture(Pipelines.TEXT, BADGE, 0, 0, 0f, 0f, 128, 128, 128, 128, 128, 128, argb);
        c.getMatrices().popMatrix();
    }

    /** Пульс - старый логотип. */
    public static void iconPulse(DrawContext c, float x, float y, float s, int argb) {
        float u = s / 16f;
        float w = 1.7f * u;
        line(c, x + 0.5f * u, y + 8 * u, x + 4.5f * u, y + 8 * u, w, argb);
        line(c, x + 4.5f * u, y + 8 * u, x + 6.8f * u, y + 1.8f * u, w, argb);
        line(c, x + 6.8f * u, y + 1.8f * u, x + 9.4f * u, y + 14.2f * u, w, argb);
        line(c, x + 9.4f * u, y + 14.2f * u, x + 11.4f * u, y + 8 * u, w, argb);
        line(c, x + 11.4f * u, y + 8 * u, x + 15.5f * u, y + 8 * u, w, argb);
    }

    /** Ползунки (Visuals). */
    public static void iconSliders(DrawContext c, float x, float y, float s, int argb) {
        float u = s / 16f;
        rect(c, x + 1 * u, y + 4 * u, 14 * u, 1.5f * u, argb);
        rect(c, x + 1 * u, y + 11 * u, 14 * u, 1.5f * u, argb);
        circle(c, x + 10 * u, y + 4.75f * u, 2.4f * u, argb);
        circle(c, x + 5 * u, y + 11.75f * u, 2.4f * u, argb);
    }

    /** Сетка (HUD). */
    public static void iconGrid(DrawContext c, float x, float y, float s, int argb) {
        float u = s / 16f;
        rrect(c, x + 1 * u, y + 1 * u, 6 * u, 6 * u, 1.5f * u, argb);
        rrect(c, x + 9 * u, y + 1 * u, 6 * u, 6 * u, 1.5f * u, argb);
        rrect(c, x + 1 * u, y + 9 * u, 6 * u, 6 * u, 1.5f * u, argb);
        rrect(c, x + 9 * u, y + 9 * u, 6 * u, 6 * u, 1.5f * u, argb);
    }

    /** Шестерёнка (Utilities). */
    public static void iconGear(DrawContext c, float x, float y, float s, int argb) {
        float u = s / 16f;
        circleOutline(c, x + 8 * u, y + 8 * u, 5 * u, argb);
        circleOutline(c, x + 8 * u, y + 8 * u, 4.2f * u, argb);
        rect(c, x + 7 * u, y + 0.5f * u, 2 * u, 3 * u, argb);
        rect(c, x + 7 * u, y + 12.5f * u, 2 * u, 3 * u, argb);
        rect(c, x + 0.5f * u, y + 7 * u, 3 * u, 2 * u, argb);
        rect(c, x + 12.5f * u, y + 7 * u, 3 * u, 2 * u, argb);
        circle(c, x + 8 * u, y + 8 * u, 1.6f * u, argb);
    }

    /** Крест из стрелок (редактор HUD). */
    public static void iconMove(DrawContext c, float x, float y, float s, int argb) {
        float u = s / 16f;
        rect(c, x + 7.2f * u, y + 1 * u, 1.6f * u, 14 * u, argb);
        rect(c, x + 1 * u, y + 7.2f * u, 14 * u, 1.6f * u, argb);
        rect(c, x + 5.5f * u, y + 2.5f * u, 5 * u, 1.4f * u, argb);
        rect(c, x + 5.5f * u, y + 12.1f * u, 5 * u, 1.4f * u, argb);
        rect(c, x + 2.5f * u, y + 5.5f * u, 1.4f * u, 5 * u, argb);
        rect(c, x + 12.1f * u, y + 5.5f * u, 1.4f * u, 5 * u, argb);
    }

    /** Закрыть (X). */
    public static void iconClose(DrawContext c, float x, float y, float s, int argb) {
        float t = Math.max(1.4f, s / 7f);
        line(c, x, y, x + s, y + s, t, argb);
        line(c, x + s, y, x, y + s, t, argb);
    }
}
