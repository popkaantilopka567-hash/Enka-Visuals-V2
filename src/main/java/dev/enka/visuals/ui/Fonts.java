package dev.enka.visuals.ui;

import dev.enka.visuals.render.SdfFont;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Текст интерфейса. Основной шрифт - Subkultur, запасной (для символов, которых в нём нет) - DejaVu Sans.
 * Чтобы использовать свой шрифт, положите файл {@code config/enkavisuals/font.ttf}: он станет основным.
 * Отрисовка - SDF (см. {@link SdfFont}), поэтому текст не пикселизуется при любом масштабе.
 */
public final class Fonts {
    /** Оставлено для совместимости: SDF-шрифту подсказка масштаба не нужна. */
    public static float scaleHint = 1f;

    private static SdfFont font;
    private static boolean failed;

    private Fonts() {
    }

    private static SdfFont font() {
        if (font != null || failed) return font;
        try {
            List<Identifier> res = new ArrayList<>();
            res.add(Identifier.of("enkavisuals", "font/subkultur.ttf"));
            res.add(Identifier.of("enkavisuals", "font/fallback.ttf"));
            Path custom = FabricLoader.getInstance().getConfigDir().resolve("enkavisuals").resolve("font.ttf");
            if (Files.isRegularFile(custom)) {
                try {
                    font = SdfFont.fromFiles(custom, FabricLoader.getInstance().getModContainer("enkavisuals")
                            .flatMap(c -> c.findPath("assets/enkavisuals/font/subkultur.ttf")).orElseThrow(),
                            FabricLoader.getInstance().getModContainer("enkavisuals")
                                    .flatMap(c -> c.findPath("assets/enkavisuals/font/fallback.ttf")).orElseThrow());
                    return font;
                } catch (Exception ignored) {
                    // битый пользовательский шрифт - используем встроенный
                }
            }
            font = SdfFont.fromResources(res.toArray(new Identifier[0]));
        } catch (Exception e) {
            failed = true;
        }
        return font;
    }

    /** Ширина строки при высоте em = size. */
    public static float width(String s, float size) {
        SdfFont f = font();
        if (f == null) return s == null ? 0f : s.length() * size * 0.55f;
        return f.width(s, size);
    }

    /** Высота заглавной буквы. */
    public static float cap(float size) {
        SdfFont f = font();
        return f == null ? size * 0.7f : f.cap(size);
    }

    /** Рисует строку; (x, y) - левая граница и верх заглавных букв. */
    public static void draw(DrawContext ctx, String s, float x, float y, float size, int argb) {
        if (s == null || s.isEmpty()) return;
        argb = Draw.mul(argb);
        if ((argb >>> 24) == 0) return;
        SdfFont f = font();
        if (f != null) f.draw(ctx, s, x, y, size, argb);
    }

    public static void drawRight(DrawContext ctx, String s, float right, float y, float size, int argb) {
        draw(ctx, s, right - width(s, size), y, size, argb);
    }

    public static void drawCentered(DrawContext ctx, String s, float cx, float y, float size, int argb) {
        draw(ctx, s, cx - width(s, size) / 2f, y, size, argb);
    }
}
