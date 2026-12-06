package dev.enka.visuals.hud;

import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.ui.Anim;
import dev.enka.visuals.ui.Draw;
import dev.enka.visuals.ui.Fonts;
import dev.enka.visuals.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Базовый HUD-виджет. Координаты хранятся как доли свободного места на экране (fx, fy: 0..1),
 * поэтому позиция сохраняется при смене разрешения. Содержимое рисуется в своих единицах
 * (примерно пиксели Full HD), а общий масштаб задаётся в {@link #frame}.
 */
public abstract class Widget {
    public final Module module;
    public final String label;
    public final float defX, defY;
    public float fx, fy;

    /** Размер содержимого в единицах виджета (задаётся в measure). */
    protected float w = 100f, h = 30f;
    /** Последний прямоугольник на экране в пикселях (для редактора HUD). */
    public float boxX, boxY, boxW, boxH;

    private float vis;

    protected Widget(String moduleId, String label, float defX, float defY) {
        this.module = ModuleManager.get(moduleId);
        this.label = label;
        this.defX = defX;
        this.defY = defY;
        this.fx = defX;
        this.fy = defY;
    }

    public void resetPosition() {
        fx = defX;
        fy = defY;
    }

    /** Есть ли что показывать прямо сейчас. */
    protected boolean active(boolean editing) {
        return true;
    }

    /** Обновление состояния/анимаций, вызывается каждый кадр. */
    protected void update(float dt, boolean editing) {
    }

    /** Вычислить размер w, h. */
    protected abstract void measure(boolean editing);

    /** Нарисовать содержимое в (0,0). */
    protected abstract void draw(DrawContext c, boolean editing);

    /**
     * Один кадр виджета. Все координаты в пикселях кадра: матрица уже масштабирована на 1/guiScale.
     */
    public final void frame(DrawContext c, float fbW, float fbH, float scale, boolean editing, float dt) {
        if (editing ? !module.enabled : module.toggleAnim < 0.02f) return;
        float savedHint = Fonts.scaleHint;
        Fonts.scaleHint = scale;
        update(dt, editing);
        boolean show = active(editing);
        vis = Anim.step(vis, show ? 1f : 0f, 12f, dt);
        if (!editing && vis < 0.02f) {
            Fonts.scaleHint = savedHint;
            return;
        }
        measure(editing);

        float sw = w * scale, sh = h * scale;
        float margin = 16f * scale;
        float x = margin + fx * Math.max(0f, fbW - sw - margin * 2f);
        float y = margin + fy * Math.max(0f, fbH - sh - margin * 2f);
        boxX = x;
        boxY = y;
        boxW = sw;
        boxH = sh;

        float saved = Draw.alpha;
        Draw.alpha = saved * (editing ? 1f : module.toggleAnim) * (editing ? Math.max(vis, 0.55f) : vis);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(Math.round(x), Math.round(y));
        c.getMatrices().scale(scale, scale);
        draw(c, editing);
        c.getMatrices().popMatrix();
        Draw.alpha = saved;
        Fonts.scaleHint = savedHint;
    }

    // ------------------------------------------------------------------ общие куски оформления

    protected static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }

    protected static int fg() {
        return Theme.opaque(Theme.FG);
    }

    protected static int accent() {
        return Theme.opaque(Theme.accent());
    }

    protected static int muted() {
        return Theme.opaque(Theme.muted());
    }

    /** Тёмная полупрозрачная плашка с тонкой рамкой. */
    protected static void panel(DrawContext c, float x, float y, float w, float h, float r) {
        Draw.rrect(c, x, y, w, h, r, Theme.argb(Theme.BG, 0.80f));
        Draw.rrectOutline(c, x, y, w, h, r, Theme.argb(Theme.FG, 0.09f));
    }

    /** Y верха текста, чтобы строка размера size стояла по центру блока высотой boxH. */
    protected static float midY(float boxH, float size) {
        return (boxH - Fonts.cap(size)) / 2f;
    }

    protected static String fit(String s, float size, float maxW) {
        if (Fonts.width(s, size) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && Fonts.width(t + "..", size) > maxW) t = t.substring(0, t.length() - 1);
        return t + "..";
    }
}
