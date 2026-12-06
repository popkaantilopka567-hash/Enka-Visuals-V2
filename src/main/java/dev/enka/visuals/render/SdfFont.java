package dev.enka.visuals.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Шрифт из любого TTF/OTF. Глифы растеризуются в поле расстояний (SDF, stb_truetype) по мере
 * появления в тексте и складываются в динамический атлас. Шейдер {@code sdftext} рисует их чётко
 * при любом размере и масштабе интерфейса. Несколько файлов образуют цепочку: если в первом шрифте
 * нет символа, берётся следующий.
 */
public final class SdfFont implements AutoCloseable {
    /** Размер em в пикселях атласа. */
    private static final int EM_PX = 48;
    /** Поле вокруг глифа в пикселях атласа (дальность SDF). */
    private static final int PAD = 6;
    private static final int PAGE = 1024;
    private static final AtomicInteger IDS = new AtomicInteger();

    private static final class Face {
        STBTTFontinfo info;
        ByteBuffer data;
        float scale;
    }

    private static final class Page {
        Identifier id;
        NativeImageBackedTexture texture;
        NativeImage image;
        int penX, penY, rowH;
        boolean dirty;
    }

    private static final class Glyph {
        Page page;
        int u, v, w, h;
        float xo, yo, adv;
    }

    private final int fontId = IDS.incrementAndGet();
    private final List<Face> faces = new ArrayList<>();
    private final List<Page> pages = new ArrayList<>();
    private final Map<Integer, Glyph> glyphs = new HashMap<>();
    private final float capRatio;

    private SdfFont(List<byte[]> files) {
        for (byte[] bytes : files) {
            Face f = new Face();
            f.data = MemoryUtil.memAlloc(bytes.length);
            f.data.put(bytes).flip();
            f.info = STBTTFontinfo.malloc();
            if (!STBTruetype.stbtt_InitFont(f.info, f.data)) {
                f.info.free();
                MemoryUtil.memFree(f.data);
                throw new IllegalArgumentException("Не удалось прочитать шрифт");
            }
            f.scale = STBTruetype.stbtt_ScaleForMappingEmToPixels(f.info, EM_PX);
            faces.add(f);
        }
        if (faces.isEmpty()) throw new IllegalArgumentException("Нет файлов шрифта");

        float cap = 0.7f;
        try (MemoryStack st = MemoryStack.stackPush()) {
            IntBuffer x0 = st.mallocInt(1), y0 = st.mallocInt(1), x1 = st.mallocInt(1), y1 = st.mallocInt(1);
            Face f = faces.get(0);
            if (STBTruetype.stbtt_GetCodepointBox(f.info, 'H', x0, y0, x1, y1)) {
                float c = y1.get(0) * f.scale / EM_PX;
                if (c > 0.2f && c < 1.2f) cap = c;
            }
        }
        capRatio = cap;
    }

    // ------------------------------------------------------------------ загрузка

    /** Из ресурсов мода/ресурспака. Первый файл главный, остальные - запасные для недостающих символов. */
    public static SdfFont fromResources(Identifier... ttf) throws IOException {
        List<byte[]> data = new ArrayList<>();
        for (Identifier id : ttf) {
            try (InputStream in = MinecraftClient.getInstance().getResourceManager().open(id)) {
                data.add(in.readAllBytes());
            }
        }
        return new SdfFont(data);
    }

    /** Из файлов на диске (например, config/enkavisuals/font.ttf). */
    public static SdfFont fromFiles(Path... files) throws IOException {
        List<byte[]> data = new ArrayList<>();
        for (Path p : files) data.add(Files.readAllBytes(p));
        return new SdfFont(data);
    }

    // ------------------------------------------------------------------ метрики

    /** Высота заглавной буквы при размере size. */
    public float cap(float size) {
        return capRatio * size;
    }

    public float width(String s, float size) {
        if (s == null || s.isEmpty()) return 0f;
        float w = 0f;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            w += glyph(cp).adv;
        }
        return w * size / EM_PX;
    }

    // ------------------------------------------------------------------ рисование

    /** (x, y) - левая граница и верх заглавных букв. Размер size - высота em в единицах текущей матрицы. */
    public void draw(DrawContext ctx, String s, float x, float y, float size, int argb) {
        if (s == null || s.isEmpty() || (argb >>> 24) == 0) return;
        float k = size / EM_PX;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y + cap(size));
        ctx.getMatrices().scale(k, k);
        float pen = 0f;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            Glyph g = glyph(cp);
            if (g.w > 0) {
                uploadIfDirty(g.page);
                ctx.drawTexture(Pipelines.TEXT, g.page.id, Math.round(pen + g.xo), Math.round(g.yo),
                        (float) g.u, (float) g.v, g.w, g.h, g.w, g.h, PAGE, PAGE, argb);
            }
            pen += g.adv;
        }
        ctx.getMatrices().popMatrix();
    }

    private static void uploadIfDirty(Page p) {
        if (p.dirty) {
            p.texture.upload();
            p.dirty = false;
        }
    }

    // ------------------------------------------------------------------ глифы

    private Glyph glyph(int cp) {
        Glyph g = glyphs.get(cp);
        if (g == null) {
            g = create(cp);
            glyphs.put(cp, g);
        }
        return g;
    }

    private Glyph create(int cp) {
        Face face = faces.get(0);
        for (Face f : faces) {
            if (STBTruetype.stbtt_FindGlyphIndex(f.info, cp) != 0) {
                face = f;
                break;
            }
        }
        Glyph g = new Glyph();
        try (MemoryStack st = MemoryStack.stackPush()) {
            IntBuffer adv = st.mallocInt(1), lsb = st.mallocInt(1);
            STBTruetype.stbtt_GetCodepointHMetrics(face.info, cp, adv, lsb);
            g.adv = adv.get(0) * face.scale;

            IntBuffer w = st.mallocInt(1), h = st.mallocInt(1), xo = st.mallocInt(1), yo = st.mallocInt(1);
            ByteBuffer bmp = STBTruetype.stbtt_GetCodepointSDF(face.info, face.scale, cp, PAD,
                    (byte) 128, 128f / PAD, w, h, xo, yo);
            if (bmp == null) return g;
            try {
                int bw = w.get(0), bh = h.get(0);
                if (bw <= 0 || bh <= 0) return g;
                Page page = pageFor(bw, bh);
                g.page = page;
                g.u = page.penX;
                g.v = page.penY;
                g.w = bw;
                g.h = bh;
                g.xo = xo.get(0);
                g.yo = yo.get(0);
                for (int yy = 0; yy < bh; yy++) {
                    for (int xx = 0; xx < bw; xx++) {
                        int a = bmp.get(yy * bw + xx) & 0xFF;
                        page.image.setColorArgb(g.u + xx, g.v + yy, (a << 24) | 0x00FFFFFF);
                    }
                }
                page.penX += bw + 1;
                page.rowH = Math.max(page.rowH, bh + 1);
                page.dirty = true;
            } finally {
                STBTruetype.stbtt_FreeSDF(bmp, 0L);
            }
        }
        return g;
    }

    /** Находит место размером w x h в последней странице атласа или создаёт новую. */
    private Page pageFor(int w, int h) {
        Page p = pages.isEmpty() ? null : pages.get(pages.size() - 1);
        if (p != null) {
            if (p.penX + w > PAGE) {
                p.penX = 0;
                p.penY += p.rowH;
                p.rowH = 0;
            }
            if (p.penY + h <= PAGE) return p;
        }
        p = new Page();
        p.id = Identifier.of("enkavisuals", "dynamic/font_" + fontId + "_" + pages.size());
        p.image = new NativeImage(PAGE, PAGE, true);
        int n = pages.size();
        int fid = fontId;
        p.texture = new NativeImageBackedTexture(() -> "enkavisuals_font_" + fid + "_" + n, p.image);
        MinecraftClient.getInstance().getTextureManager().registerTexture(p.id, p.texture);
        pages.add(p);
        return p;
    }

    @Override
    public void close() {
        for (Page p : pages) {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(p.id);
        }
        pages.clear();
        glyphs.clear();
        for (Face f : faces) {
            f.info.free();
            MemoryUtil.memFree(f.data);
        }
        faces.clear();
    }
}
