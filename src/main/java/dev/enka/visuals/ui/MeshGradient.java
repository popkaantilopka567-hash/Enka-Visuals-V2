package dev.enka.visuals.ui;

import dev.enka.visuals.render.RenderUtil;
import net.minecraft.client.gui.DrawContext;

/**
 * Анимированный mesh gradient на чёрном фоне. Цвета выводятся из акцентного цвета (сам акцент,
 * его соседи по оттенку, светлый и тёмный варианты). Поле цвета считается в узлах сетки, а ячейки
 * рисуются прямоугольниками с цветом в каждом углу - получается плавная "сетчатая" заливка.
 */
public final class MeshGradient {
    private static final int NX = 16, NY = 10;
    private static final long START = System.nanoTime();

    private MeshGradient() {
    }

    /** Рисует градиент в прямоугольнике (x, y, w, h) текущих координат. */
    public static void draw(DrawContext ctx, float x, float y, float w, float h) {
        float t = (System.nanoTime() - START) / 1e9f;
        int acc = Theme.accent() & 0xFFFFFF;
        int[] pal = {
                acc,
                hueShift(acc, 38f, 1.0f, 0.95f),
                hueShift(acc, -42f, 0.9f, 0.75f),
                hueShift(acc, 0f, 0.55f, 1.15f),
                hueShift(acc, 180f, 0.6f, 0.5f)
        };
        float[] str = {0.95f, 0.75f, 0.85f, 0.55f, 0.35f};
        // центры "пятен" медленно гуляют по фигурам Лиссажу (координаты 0..1)
        float[][] blobs = new float[5][3];
        for (int i = 0; i < 5; i++) {
            float sp = 0.07f + i * 0.023f;
            blobs[i][0] = 0.5f + 0.42f * (float) Math.sin(t * sp * 2.1f + i * 1.7f);
            blobs[i][1] = 0.5f + 0.40f * (float) Math.cos(t * sp * 1.6f + i * 2.3f);
            blobs[i][2] = 0.38f + 0.10f * (float) Math.sin(t * 0.21f + i);
        }

        int[] node = new int[(NX + 1) * (NY + 1)];
        float aspect = w / Math.max(1f, h);
        for (int j = 0; j <= NY; j++) {
            for (int i = 0; i <= NX; i++) {
                float u = i / (float) NX, v = j / (float) NY;
                float r = 0.012f, g = 0.012f, b = 0.016f;
                for (int k = 0; k < 5; k++) {
                    float dx = (u - blobs[k][0]) * aspect, dy = v - blobs[k][1];
                    float rad = blobs[k][2];
                    float wgt = (float) Math.exp(-(dx * dx + dy * dy) / (rad * rad)) * str[k];
                    int c = pal[k];
                    r += ((c >> 16) & 255) / 255f * wgt;
                    g += ((c >> 8) & 255) / 255f * wgt;
                    b += (c & 255) / 255f * wgt;
                }
                // мягкое "сжатие" ярких участков, чтобы не было пересвета
                r = r / (1f + r * 0.6f) * 1.25f;
                g = g / (1f + g * 0.6f) * 1.25f;
                b = b / (1f + b * 0.6f) * 1.25f;
                node[j * (NX + 1) + i] = 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
            }
        }
        float cw = w / NX, ch = h / NY;
        for (int j = 0; j < NY; j++) {
            for (int i = 0; i < NX; i++) {
                int tl = node[j * (NX + 1) + i], tr = node[j * (NX + 1) + i + 1];
                int bl = node[(j + 1) * (NX + 1) + i], br = node[(j + 1) * (NX + 1) + i + 1];
                // лёгкий нахлёст, чтобы не было швов между ячейками
                RenderUtil.roundedRect(ctx, x + i * cw - 0.5f, y + j * ch - 0.5f, cw + 1f, ch + 1f, 0f,
                        Draw.mul(tl), Draw.mul(tr), Draw.mul(br), Draw.mul(bl));
            }
        }
        // виньетка к краям
        RenderUtil.verticalGradient(ctx, x, y, w, h * 0.35f, 0f, Draw.mul(0x66000000), 0x00000000);
        RenderUtil.verticalGradient(ctx, x, y + h * 0.65f, w, h * 0.35f, 0f, 0x00000000, Draw.mul(0x80000000));
    }

    private static int clamp(float f) {
        return Math.max(0, Math.min(255, Math.round(f * 255f)));
    }

    /** Сдвиг оттенка (градусы), насыщенности и яркости цвета RGB. */
    public static int hueShift(int rgb, float deg, float satMul, float valMul) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float hue = 0f;
        if (d > 1e-5f) {
            if (max == r) hue = ((g - b) / d) % 6f;
            else if (max == g) hue = (b - r) / d + 2f;
            else hue = (r - g) / d + 4f;
            hue *= 60f;
        }
        float sat = max <= 0f ? 0f : d / max;
        hue = ((hue + deg) % 360f + 360f) % 360f;
        sat = Math.max(0f, Math.min(1f, sat * satMul));
        float val = Math.max(0f, Math.min(1f, max * valMul));
        float c = val * sat, xx = c * (1f - Math.abs((hue / 60f) % 2f - 1f)), m = val - c;
        float rr, gg, bb;
        if (hue < 60) { rr = c; gg = xx; bb = 0; }
        else if (hue < 120) { rr = xx; gg = c; bb = 0; }
        else if (hue < 180) { rr = 0; gg = c; bb = xx; }
        else if (hue < 240) { rr = 0; gg = xx; bb = c; }
        else if (hue < 300) { rr = xx; gg = 0; bb = c; }
        else { rr = c; gg = 0; bb = xx; }
        return (clamp(rr + m) << 16) | (clamp(gg + m) << 8) | clamp(bb + m);
    }
}
