package dev.enka.visuals.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Рисование без пикселей: скруглённые прямоугольники, градиенты, контуры, свечение/размытие, линии и
 * кастомные шрифты. Фигуры считаются в шейдере как поля расстояний (SDF), поэтому края гладкие при любом
 * масштабе интерфейса и любом положении (в том числе дробном).
 *
 * <p>Все координаты - в единицах текущей матрицы {@link DrawContext#getMatrices()}; цвета - ARGB.
 * Вызывать нужно из потока рендера (в render-методах экранов и HUD).
 *
 * <pre>{@code
 * RenderUtil.roundedRect(ctx, 10, 10, 120, 40, 12, 0xFF16080A);
 * RenderUtil.gradient(ctx, 10, 60, 120, 40, 12, 0xFFEBCCB2, 0xFFF9F3E8, 45f);
 * RenderUtil.glow(ctx, 10, 10, 120, 40, 12, 24f, 0x80EBCCB2);   // рисовать ДО самой фигуры
 * RenderUtil.outline(ctx, 10, 10, 120, 40, 12, 1f, 0x30F9F3E8);
 * RenderUtil.text(font, ctx, "Привет", 20, 20, 14f, 0xFFF9F3E8);
 * }</pre>
 */
public final class RenderUtil {
    private RenderUtil() {
    }

    // ================================================================== заливка

    public static void rect(DrawContext ctx, float x, float y, float w, float h, int argb) {
        roundedRect(ctx, x, y, w, h, 0f, argb);
    }

    public static void roundedRect(DrawContext ctx, float x, float y, float w, float h, float radius, int argb) {
        shape(ctx, Pipelines.SHAPE_FILL, x, y, w, h, radius, 0f, 0f, argb, argb, argb, argb);
    }

    /** Заливка с отдельным цветом в каждом углу (между углами цвет интерполируется плавно). */
    public static void roundedRect(DrawContext ctx, float x, float y, float w, float h, float radius,
                                   int topLeft, int topRight, int bottomRight, int bottomLeft) {
        shape(ctx, Pipelines.SHAPE_FILL, x, y, w, h, radius, 0f, 0f, topLeft, topRight, bottomRight, bottomLeft);
    }

    /**
     * Линейный градиент под любым углом: 0 - слева направо, 90 - сверху вниз, 45 - по диагонали.
     * Цвета интерполируются вместе с альфой.
     */
    public static void gradient(DrawContext ctx, float x, float y, float w, float h, float radius,
                                int from, int to, float angleDeg) {
        double a = Math.toRadians(angleDeg);
        float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
        float extent = Math.abs(w * dx) + Math.abs(h * dy);
        if (extent < 1e-4f) {
            roundedRect(ctx, x, y, w, h, radius, from);
            return;
        }
        int tl = lerp(from, to, corner(-w / 2f, -h / 2f, dx, dy, extent));
        int tr = lerp(from, to, corner(w / 2f, -h / 2f, dx, dy, extent));
        int br = lerp(from, to, corner(w / 2f, h / 2f, dx, dy, extent));
        int bl = lerp(from, to, corner(-w / 2f, h / 2f, dx, dy, extent));
        roundedRect(ctx, x, y, w, h, radius, tl, tr, br, bl);
    }

    public static void verticalGradient(DrawContext ctx, float x, float y, float w, float h, float radius, int top, int bottom) {
        roundedRect(ctx, x, y, w, h, radius, top, top, bottom, bottom);
    }

    public static void horizontalGradient(DrawContext ctx, float x, float y, float w, float h, float radius, int left, int right) {
        roundedRect(ctx, x, y, w, h, radius, left, right, right, left);
    }

    public static void circle(DrawContext ctx, float cx, float cy, float radius, int argb) {
        roundedRect(ctx, cx - radius, cy - radius, radius * 2f, radius * 2f, radius, argb);
    }

    // ================================================================== контуры и линии

    /** Контур толщиной thickness (минимум ~1 физический пиксель), лежит внутри границы фигуры. */
    public static void outline(DrawContext ctx, float x, float y, float w, float h, float radius, float thickness, int argb) {
        shape(ctx, Pipelines.SHAPE_OUTLINE, x, y, w, h, radius, thickness, 0f, argb, argb, argb, argb);
    }

    public static void circleOutline(DrawContext ctx, float cx, float cy, float radius, float thickness, int argb) {
        outline(ctx, cx - radius, cy - radius, radius * 2f, radius * 2f, radius, thickness, argb);
    }

    /** Отрезок с круглыми концами. */
    public static void line(DrawContext ctx, float x1, float y1, float x2, float y2, float thickness, int argb) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        float cos = len < 1e-4f ? 1f : dx / len, sin = len < 1e-4f ? 0f : dy / len;
        float w = len + thickness;
        shape(ctx, Pipelines.SHAPE_FILL, (x1 + x2) / 2f - w / 2f, (y1 + y2) / 2f - thickness / 2f, w, thickness,
                thickness / 2f, 0f, 0f, argb, argb, argb, argb, cos, sin);
    }

    // ================================================================== свечение и размытие

    /**
     * Мягкое свечение/тень снаружи фигуры. Внутри фигуры цвет полный, наружу плавно затухает на
     * spread единиц. Рисуется под самой фигурой. Альфа цвета - сила свечения.
     */
    public static void glow(DrawContext ctx, float x, float y, float w, float h, float radius, float spread, int argb) {
        if (spread <= 0f) return;
        shape(ctx, Pipelines.SHAPE_GLOW, x, y, w, h, radius, spread, spread, argb, argb, argb, argb);
    }

    /** Тень: свечение, сдвинутое на (dx, dy). */
    public static void shadow(DrawContext ctx, float x, float y, float w, float h, float radius, float spread,
                              float dx, float dy, int argb) {
        glow(ctx, x + dx, y + dy, w, h, radius, spread, argb);
    }

    /** Круглое мягкое пятно света с центром (cx, cy). */
    public static void radialGlow(DrawContext ctx, float cx, float cy, float radius, int argb) {
        if (radius <= 0f) return;
        shape(ctx, Pipelines.SHAPE_GLOW, cx, cy, 0f, 0f, 0f, radius, radius, argb, argb, argb, argb);
    }

    /** Размытая фигура: граница размыта на blur единиц в обе стороны (аналог blur-фильтра для формы). */
    public static void blurredRect(DrawContext ctx, float x, float y, float w, float h, float radius, float blur, int argb) {
        if (blur <= 0f) {
            roundedRect(ctx, x, y, w, h, radius, argb);
            return;
        }
        shape(ctx, Pipelines.SHAPE_SOFT, x, y, w, h, radius, blur, blur, argb, argb, argb, argb);
    }

    /**
     * Размывает всё, что уже нарисовано на экране под этим вызовом (гауссово размытие движка, сила - из
     * настройки "Размытие фона меню"). Допускается один вызов за кадр; повторный игнорируется.
     */
    public static void blurBackdrop(DrawContext ctx) {
        try {
            ctx.applyBlur();
        } catch (RuntimeException ignored) {
            // уже размывали в этом кадре
        }
    }

    // ================================================================== шрифты

    /** Загрузить шрифт из ресурсов (первый - основной, остальные - запасные для недостающих символов). */
    public static SdfFont loadFont(Identifier... ttf) throws IOException {
        return SdfFont.fromResources(ttf);
    }

    /** Загрузить шрифт из файлов на диске. */
    public static SdfFont loadFont(Path... files) throws IOException {
        return SdfFont.fromFiles(files);
    }

    /** Нарисовать текст: (x, y) - левая граница и верх заглавных букв, size - высота em. */
    public static void text(SdfFont font, DrawContext ctx, String s, float x, float y, float size, int argb) {
        font.draw(ctx, s, x, y, size, argb);
    }

    public static float textWidth(SdfFont font, String s, float size) {
        return font.width(s, size);
    }

    // ================================================================== цвет

    /** Смешивание двух ARGB-цветов (включая альфу), t = 0..1. */
    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (int) (((a >>> 24) & 0xFF) + (((b >>> 24) & 0xFF) - ((a >>> 24) & 0xFF)) * t);
        int ar = (int) (((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int ag = (int) (((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int ab = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (aa << 24) | (ar << 16) | (ag << 8) | ab;
    }

    private static float corner(float px, float py, float dx, float dy, float extent) {
        return (px * dx + py * dy) / extent + 0.5f;
    }

    // ================================================================== ядро

    private static void shape(DrawContext ctx, RenderPipeline pipe, float x, float y, float w, float h, float radius,
                              float param, float outset, int c0, int c1, int c2, int c3) {
        shape(ctx, pipe, x, y, w, h, radius, param, outset, c0, c1, c2, c3, 1f, 0f);
    }

    private static void shape(DrawContext ctx, RenderPipeline pipe, float x, float y, float w, float h, float radius,
                              float param, float outset, int c0, int c1, int c2, int c3, float rotCos, float rotSin) {
        if (w < 0f || h < 0f) return;
        if (((c0 | c1 | c2 | c3) >>> 24) == 0) return;
        float hw = w / 2f, hh = h / 2f;
        float r = Math.max(0f, Math.min(radius, Math.min(hw, hh)));
        // поля для сглаживания краёв: ~2 физических пикселя в единицах текущей матрицы
        float pad = 2f / pixelsPerUnit(ctx);
        float margin = outset + pad;
        ShapeElement.submit(ctx, pipe, x + hw, y + hh, hw + margin, hh + margin, rotCos, rotSin, hw, hh, r, param,
                new int[]{c0, c1, c2, c3});
    }

    /** Сколько физических пикселей экрана в одной единице текущей матрицы. */
    private static float pixelsPerUnit(DrawContext ctx) {
        var m = ctx.getMatrices();
        float s = (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01());
        float gs = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        return Math.max(1e-3f, s * gs);
    }
}
