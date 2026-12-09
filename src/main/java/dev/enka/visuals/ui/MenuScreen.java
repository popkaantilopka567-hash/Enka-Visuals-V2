package dev.enka.visuals.ui;

import dev.enka.visuals.hud.HudEditorScreen;
import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.Module.Category;
import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.module.Setting;
import dev.enka.visuals.render.RenderUtil;
import dev.enka.visuals.util.Compat;
import dev.enka.visuals.util.Config;
import dev.enka.visuals.util.Input;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Главное меню Enka Visuals в стиле Apple: боковая панель с навигацией, крупный заголовок, карточки
 * модулей и выезжающая панель настроек. Всё рисуется в "дизайн-единицах" (панель W x H), которые
 * масштабируются под размер окна. Мышь опрашивается через GLFW (см. {@link Input}), поэтому класс
 * не зависит от сигнатур событий мыши, менявшихся в 1.21.x.
 */
public final class MenuScreen extends Screen {
    // ---- геометрия (дизайн-единицы)
    private static final float W = 860f, H = 560f;
    private static final float SB = 204f;                       // ширина боковой панели
    private static final float CX = SB + 32f, RPAD = 32f, CGAP = 14f;
    private static final float CARD_W = (W - CX - RPAD - CGAP) / 2f, CARD_H = 64f, GAP = 10f, GRID_Y = 112f;
    private static final float FOOT_Y = H - 64f;
    private static final float DX = W - 340f, DY = 96f, DW = 316f, DH = FOOT_Y - 96f - 12f;
    private static final float NAV_X = 14f, NAV_W = SB - 28f, NAV_H = 40f, NAV_Y = 104f, NAV_GAP = 6f;
    private static final String[] NAV_LABELS = {"Visuals", "HUD", "Utilities", "Edit HUD"};
    private static final String[] SUBTITLES = {
            "Customize how the game looks",
            "Choose what is shown on screen",
            "Menu and interface options"};

    private final Category[] cats = Category.values();
    private final Anim.Clock clock = new Anim.Clock();

    private Category tab = Category.VISUALS;
    private float open, enter = 1f, drawer, time;
    private Module drawerMod;
    private Module shownDrawer;
    private final float[] navAnim = new float[4];
    private final float[] navHover = new float[4];
    private float closeHover, doneHover, resetHover;
    private Setting dragging;
    private float kLock = -1f;
    private boolean prevL = true, prevR = true;
    private int hoverId = -1;
    /** Прокрутка сетки карточек (дизайн-единицы): цель и анимированное значение. */
    private float scroll, scrollAnim;
    private static final float VIEW_BOTTOM = FOOT_Y - 8f;

    // раскладка текущего кадра
    private float k = 1f, ox, oy, gs = 1f, fbW, fbH;

    public MenuScreen() {
        super(Text.literal("Enka Visuals"));
    }

    @Override
    protected void init() {
        // клик, которым открыли экран (например, возврат из редактора HUD), не должен сработать повторно
        prevL = true;
        prevR = true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        Config.save();
        super.close();
    }

    // =================================================================== кадр

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float dt = clock.dt();
        time += dt;
        ModuleManager.stepAnims();
        open = Anim.step(open, 1f, 9f, dt);
        enter = Anim.step(enter, 1f, 7f, dt);
        drawer = Anim.step(drawer, drawerMod != null ? 1f : 0f, 13f, dt);
        if (drawerMod != null && shownDrawer != drawerMod) {
            // при открытии панели плашки сегментов сразу встают на текущее значение
            for (Setting st : drawerMod.settings) if (st.type == Setting.Type.MODE) st.anim = st.mode;
        }
        if (drawerMod != null) shownDrawer = drawerMod;
        if (drawer < 0.01f && drawerMod == null) shownDrawer = null;
        float ease = Anim.easeOut(open);

        gs = (float) mc.getWindow().getScaleFactor();
        fbW = mc.getWindow().getFramebufferWidth();
        fbH = mc.getWindow().getFramebufferHeight();

        float kLive = Math.max(0.4f, Math.min(2.5f, Math.min(0.62f * fbW / W, 0.88f * fbH / H) * ModuleManager.MENU_SCALE.v));
        if (dragging == ModuleManager.MENU_SCALE) {
            if (kLock < 0f) kLock = k > 0f ? k : kLive;
            k = kLock;
        } else {
            kLock = -1f;
            k = kLive;
        }
        ox = (fbW - W * k) / 2f;
        oy = (fbH - H * k) / 2f;
        float lx = (mouseX * gs - ox) / k;
        float ly = (mouseY * gs - oy) / k;

        float savedHint = Fonts.scaleHint;
        float savedAlpha = Draw.alpha;
        Fonts.scaleHint = k;

        boolean l = Input.mouse(0), r = Input.mouse(1);
        boolean pl = l && !prevL, pr = r && !prevR;
        prevL = l;
        prevR = r;
        handleInput(lx, ly, pl, pr, l, mc);

        Draw.alpha = ease;
        drawBackdrop(ctx, ease);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);
        ctx.getMatrices().translate(ox, oy + (1f - ease) * 14f * k);
        ctx.getMatrices().scale(k, k);
        float pop = 0.965f + 0.035f * ease;
        ctx.getMatrices().translate(W / 2f, H / 2f);
        ctx.getMatrices().scale(pop, pop);
        ctx.getMatrices().translate(-W / 2f, -H / 2f);

        drawPanel(ctx, lx, ly, dt);
        ctx.getMatrices().popMatrix();

        Draw.alpha = savedAlpha;
        Fonts.scaleHint = savedHint;
    }

    // =================================================================== фон

    private void drawBackdrop(DrawContext ctx, float ease) {
        if (ModuleManager.on("menublur")) RenderUtil.blurBackdrop(ctx);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);
        Draw.rect(ctx, 0, 0, fbW, fbH, Theme.argb(0x000000, 0.45f));
        if (ModuleManager.on("menuglow")) {
            int acc = Theme.accent();
            float sx = (float) Math.sin(time * 0.35f), cy = (float) Math.cos(time * 0.28f);
            Draw.blob(ctx, fbW * 0.22f + sx * fbW * 0.03f, fbH * 0.74f + cy * fbH * 0.03f, fbH * 0.55f, acc, 0.55f);
            Draw.blob(ctx, fbW * 0.80f - sx * fbW * 0.03f, fbH * 0.22f - cy * fbH * 0.03f, fbH * 0.45f, acc, 0.40f);
        }
        ctx.getMatrices().popMatrix();
    }

    // =================================================================== панель

    private static float navY(int i) {
        return NAV_Y + i * (NAV_H + NAV_GAP) + (i == 3 ? 14f : 0f);
    }

    private void drawPanel(DrawContext c, float lx, float ly, float dt) {
        int acc = Theme.opaque(Theme.accent());
        Draw.glow(c, 0, 0, W, H, 26f, 0x000000, 46f, 1.0f);
        if (ModuleManager.on("menuglow")) Draw.glow(c, 0, 0, W, H, 26f, Theme.accent(), 28f, 0.16f);
        Draw.rrect(c, 0, 0, W, H, 26f, Draw.withAlpha(Theme.opaque(Theme.BG), 0.95f));
        Draw.rrectOutline(c, 0, 0, W, H, 26f, Theme.argb(Theme.FG, 0.09f));

        drawSidebar(c, lx, ly, dt);

        // ---- заголовок страницы
        Fonts.draw(c, tab.label, CX, 34f, 30f, Theme.opaque(Theme.FG));
        Fonts.draw(c, SUBTITLES[tab.ordinal()], CX, 74f, 13f, Theme.muted());
        boolean overClose = in(lx, ly, W - 58f, 22f, 34f, 34f);
        closeHover = Anim.step(closeHover, overClose ? 1f : 0f, 16f, dt);
        Draw.circle(c, W - 41f, 39f, 14f, Theme.argb(Theme.FG, 0.04f + 0.08f * closeHover));
        Draw.iconClose(c, W - 46f, 34f, 10f, Theme.lerp(Theme.muted(), Theme.opaque(Theme.FG), closeHover));

        // ---- карточки
        List<Module> list = ModuleManager.of(tab);
        boolean blocked = drawerMod != null && drawer > 0.4f && in(lx, ly, DX, DY, DW, DH);
        scroll = Math.max(0f, Math.min(maxScroll(list.size()), scroll));
        scrollAnim = Anim.step(scrollAnim, scroll, 14f, dt);
        int newHover = -1;
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float x = CX + (i % 2) * (CARD_W + CGAP);
            float y = cardY(i);
            float vis = cardVis(y);
            if (vis <= 0.01f) continue;
            float t = Anim.easeOut(Anim.clamp01(enter * 1.6f - Math.max(0, i - firstRow() * 2) * 0.10f)) * vis;
            float dy = (1f - t) * 10f;
            boolean hov = !blocked && vis > 0.6f && ly >= GRID_Y && ly <= VIEW_BOTTOM && in(lx, ly, x, y, CARD_W, CARD_H);
            if (hov) newHover = i;
            m.hoverAnim = Anim.step(m.hoverAnim, hov ? 1f : 0f, 16f, dt);
            float saved = Draw.alpha;
            Draw.alpha = saved * t;
            drawCard(c, m, x, y + dy, hov, lx, ly);
            Draw.alpha = saved;
        }
        // полоса прокрутки
        float ms = maxScroll(list.size());
        if (ms > 0f) {
            float viewH = VIEW_BOTTOM - GRID_Y;
            float barH = Math.max(30f, viewH * viewH / (viewH + ms));
            float barY = GRID_Y + (viewH - barH) * (scrollAnim / ms);
            Draw.rrect(c, W - RPAD + 12f, barY, 4f, barH, 2f, Theme.argb(Theme.FG, 0.18f));
        }
        if (newHover != hoverId) {
            if (newHover >= 0) Compat.uiClick(1.9f);
            hoverId = newHover;
        }

        drawFooter(c, lx, ly, dt);
        drawDrawer(c, lx, ly, dt);
    }

    private float cardY(int i) {
        return GRID_Y + (i / 2) * (CARD_H + GAP) - scrollAnim;
    }

    private int firstRow() {
        return (int) (scrollAnim / (CARD_H + GAP));
    }

    private static float maxScroll(int count) {
        int rows = (count + 1) / 2;
        float content = rows * (CARD_H + GAP) - GAP;
        return Math.max(0f, content - (VIEW_BOTTOM - GRID_Y));
    }

    /** Видимость карточки у краёв области прокрутки (мягкое затухание вместо обрезки). */
    private static float cardVis(float y) {
        float fade = CARD_H * 0.55f;
        float v = 1f;
        if (y < GRID_Y) v = Math.min(v, 1f - (GRID_Y - y) / fade);
        if (y + CARD_H > VIEW_BOTTOM) v = Math.min(v, 1f - (y + CARD_H - VIEW_BOTTOM) / fade);
        return Math.max(0f, Math.min(1f, v));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        float lx = ((float) mouseX * gs - ox) / k;
        float ly = ((float) mouseY * gs - oy) / k;
        if (drawerMod != null && drawer > 0.4f && in(lx, ly, DX, DY, DW, DH)) return true;
        scroll -= (float) verticalAmount * (CARD_H + GAP) * 0.9f;
        scroll = Math.max(0f, Math.min(maxScroll(ModuleManager.of(tab).size()), scroll));
        return true;
    }

    private void drawSidebar(DrawContext c, float lx, float ly, float dt) {
        int acc = Theme.opaque(Theme.accent());
        // разделитель
        Draw.rect(c, SB, 22f, 1f, H - 44f, Theme.argb(Theme.FG, 0.07f));

        // логотип и название
        Draw.badge(c, 20f, 26f, 32f, acc);
        Fonts.draw(c, "Enka Visuals", 62f, 30f, 16f, Theme.opaque(Theme.FG));
        Fonts.draw(c, "v1.7.0", 62f, 52f, 11f, Theme.muted());
        Draw.rect(c, 20f, 88f, SB - 40f, 1f, Theme.argb(Theme.FG, 0.07f));

        for (int i = 0; i < 4; i++) {
            float y = navY(i);
            boolean over = in(lx, ly, NAV_X, y, NAV_W, NAV_H);
            boolean act = i < 3 && cats[i] == tab;
            navHover[i] = Anim.step(navHover[i], over ? 1f : 0f, 16f, dt);
            navAnim[i] = Anim.step(navAnim[i], act ? 1f : 0f, 14f, dt);
            float a = navAnim[i];
            if (a > 0.01f) {
                Draw.rrect(c, NAV_X, y, NAV_W, NAV_H, 14f, Theme.argb(Theme.accent(), 0.20f * a));
            }
            if (navHover[i] > 0.01f && a < 0.99f) {
                Draw.rrect(c, NAV_X, y, NAV_W, NAV_H, 14f, Theme.argb(Theme.FG, 0.06f * navHover[i] * (1f - a)));
            }
            int base = Theme.lerp(Theme.muted(), Theme.opaque(Theme.FG), navHover[i]);
            int col = Theme.lerp(base, acc, a);
            float ix = NAV_X + 14f, iy = y + (NAV_H - 17f) / 2f;
            switch (i) {
                case 0:
                    Draw.iconSliders(c, ix, iy, 17f, col);
                    break;
                case 1:
                    Draw.iconGrid(c, ix, iy, 17f, col);
                    break;
                case 2:
                    Draw.iconGear(c, ix, iy, 17f, col);
                    break;
                default:
                    Draw.iconMove(c, ix, iy, 17f, col);
            }
            Fonts.draw(c, NAV_LABELS[i], NAV_X + 42f, y + NAV_H / 2f - Fonts.cap(14f) / 2f, 14f, col);
        }

        // игрок
        MinecraftClient mc = MinecraftClient.getInstance();
        String nick = mc.getSession().getUsername();
        float uy = H - 78f;
        Draw.rrect(c, NAV_X, uy, NAV_W, 52f, 16f, Theme.argb(Theme.FG, 0.05f));
        Draw.head(c, NAV_X + 12f, uy + 11f, 30f, nick);
        Draw.circle(c, NAV_X + 12f + 30f, uy + 11f + 30f, 4.4f, Theme.tone(0.05f));
        Draw.circle(c, NAV_X + 12f + 30f, uy + 11f + 30f, 3f, acc);
        Fonts.draw(c, fit(nick, 13f, NAV_W - 64f), NAV_X + 54f, uy + 12f, 13f, Theme.opaque(Theme.FG));
        Fonts.draw(c, "Player", NAV_X + 54f, uy + 31f, 11f, Theme.muted());
    }

    private void drawCard(DrawContext c, Module m, float x, float y, boolean hov, float lx, float ly) {
        float h = m.hoverAnim;
        boolean selected = m == drawerMod;
        Draw.rrect(c, x, y, CARD_W, CARD_H, 18f, Theme.lerp(Theme.tone(0.05f), Theme.tone(0.085f), h));
        int border = Theme.lerp(Theme.argb(Theme.FG, 0.07f), Theme.argb(Theme.FG, 0.16f), h);
        if (selected) border = Theme.argb(Theme.accent(), 0.65f);
        Draw.rrectOutline(c, x, y, CARD_W, CARD_H, 18f, border);

        boolean hasSettings = !m.settings.isEmpty();
        float right = x + CARD_W - 16f;
        float textMax;
        if (m.toggleable) {
            Draw.toggle(c, right - 42f, y + (CARD_H - 26f) / 2f, m.toggleAnim);
            float cxp = right - 42f - 26f;
            if (hasSettings) {
                boolean over = hov && in(lx, ly, cxp - 16f, y + 8f, 32f, CARD_H - 16f);
                chevronButton(c, cxp, y + CARD_H / 2f, over);
            }
            textMax = CARD_W - 18f - 42f - (hasSettings ? 54f : 20f) - 14f;
        } else {
            chevronButton(c, right - 12f, y + CARD_H / 2f, hov);
            if (hasSettings) {
                Fonts.drawRight(c, m.settings.get(0).valueText(), right - 34f, y + CARD_H / 2f - Fonts.cap(13f) / 2f, 13f, Theme.opaque(Theme.accent()));
            }
            textMax = CARD_W - 18f - 130f;
        }
        int nameCol = m.toggleable ? Theme.lerp(Theme.opaque(Theme.GREY), Theme.opaque(Theme.FG), m.toggleAnim) : Theme.opaque(Theme.FG);
        Fonts.draw(c, fit(m.name, 15f, textMax), x + 18f, y + 15f, 15f, nameCol);
        Fonts.draw(c, fit(m.desc, 11f, textMax), x + 18f, y + 38f, 11f, Theme.muted());
    }

    private void chevronButton(DrawContext c, float cx, float cy, boolean over) {
        Draw.circle(c, cx, cy, 12f, Theme.argb(Theme.FG, over ? 0.14f : 0.07f));
        chevron(c, cx + 1f, cy, 4f, 1, Theme.lerp(Theme.muted(), Theme.opaque(Theme.FG), over ? 1f : 0f));
    }

    /** dir: 1 - вправо, -1 - влево. */
    private static void chevron(DrawContext c, float cx, float cy, float s, int dir, int argb) {
        Draw.line(c, cx - dir * s * 0.5f, cy - s, cx + dir * s * 0.5f, cy, 1.6f, argb);
        Draw.line(c, cx + dir * s * 0.5f, cy, cx - dir * s * 0.5f, cy + s, 1.6f, argb);
    }

    // =================================================================== подвал

    private void drawFooter(DrawContext c, float lx, float ly, float dt) {
        Draw.rect(c, CX, FOOT_Y, W - CX - RPAD, 1f, Theme.argb(Theme.FG, 0.07f));
        float by = FOOT_Y + 14f;

        float rw = Fonts.width("Reset to Default", 13f) + 34f;
        boolean overReset = in(lx, ly, CX - 8f, by - 2f, rw + 16f, 38f);
        resetHover = Anim.step(resetHover, overReset ? 1f : 0f, 16f, dt);
        int rc = Theme.lerp(Theme.muted(), Theme.opaque(Theme.FG), resetHover);
        // круговая стрелка
        Draw.circleOutline(c, CX + 8f, by + 18f, 6f, rc);
        Draw.rect(c, CX + 12f, by + 9f, 5f, 1.6f, rc);
        Draw.rect(c, CX + 15.4f, by + 9f, 1.6f, 4.6f, rc);
        Fonts.draw(c, "Reset to Default", CX + 26f, by + 18f - Fonts.cap(13f) / 2f, 13f, rc);

        float bw = 112f, bh = 38f, bx = W - RPAD - bw;
        boolean overDone = in(lx, ly, bx, by, bw, bh);
        doneHover = Anim.step(doneHover, overDone ? 1f : 0f, 16f, dt);
        int acc = Theme.opaque(Theme.accent());
        if (doneHover > 0.01f) Draw.glow(c, bx, by, bw, bh, 13f, Theme.accent(), 12f, 0.5f * doneHover);
        Draw.rrect(c, bx, by, bw, bh, 13f, Theme.lerp(acc, Theme.lerp(acc, Theme.opaque(Theme.FG), 0.12f), doneHover));
        float tw = Fonts.width("Done", 14f);
        float cx0 = bx + bw / 2f - (tw + 22f) / 2f;
        Draw.line(c, cx0, by + 19f, cx0 + 4f, by + 23f, 1.8f, Theme.opaque(Theme.FG));
        Draw.line(c, cx0 + 4f, by + 23f, cx0 + 12f, by + 14f, 1.8f, Theme.opaque(Theme.FG));
        Fonts.draw(c, "Done", cx0 + 22f, by + bh / 2f - Fonts.cap(14f) / 2f, 14f, Theme.opaque(Theme.FG));
    }

    // =================================================================== панель настроек

    private static float rowH(Setting s) {
        return s.type == Setting.Type.SLIDER ? 44f : 36f;
    }

    /** Режимы показываем сегментами, если они помещаются в строке, иначе - переключателем со стрелками. */
    private static boolean segmented(Setting s) {
        if (s.modes.length > 4) return false;
        return segTotal(s) <= DW - 40f - Fonts.width(s.name, 13f) - 14f;
    }

    private static float segW(String label) {
        return Fonts.width(label, 12f) + 20f;
    }

    private static float segTotal(Setting s) {
        float t = 4f;
        for (String m : s.modes) t += segW(m);
        return t;
    }

    private void drawDrawer(DrawContext c, float lx, float ly, float dt) {
        if (shownDrawer == null) return;
        Module m = shownDrawer;
        float t = Anim.easeOut(drawer);
        float saved = Draw.alpha;
        Draw.alpha = saved * t;
        float x = DX + (1f - t) * 36f;
        float y = DY;
        int acc = Theme.opaque(Theme.accent());

        Draw.glow(c, x, y, DW, DH, 22f, 0x000000, 26f, 1.0f);
        Draw.rrect(c, x, y, DW, DH, 22f, Theme.tone(0.07f));
        Draw.rrectOutline(c, x, y, DW, DH, 22f, Theme.argb(Theme.FG, 0.12f));

        Fonts.draw(c, m.name, x + 20f, y + 18f, 17f, Theme.opaque(Theme.FG));
        boolean overClose = in(lx, ly, x + DW - 44f, y + 10f, 34f, 34f);
        Draw.circle(c, x + DW - 28f, y + 27f, 12f, Theme.argb(Theme.FG, overClose ? 0.14f : 0.07f));
        Draw.iconClose(c, x + DW - 32f, y + 23f, 8f, overClose ? Theme.opaque(Theme.FG) : Theme.muted());
        Fonts.draw(c, fit(m.desc, 11f, DW - 40f), x + 20f, y + 42f, 11f, Theme.muted());
        Draw.rect(c, x + 20f, y + 62f, DW - 40f, 1f, Theme.argb(Theme.FG, 0.08f));

        float ry = y + 70f;
        for (Setting s : m.settings) {
            float rh = rowH(s);
            switch (s.type) {
                case BOOL: {
                    s.anim = Anim.step(s.anim, s.b ? 1f : 0f, 16f, dt);
                    Fonts.draw(c, s.name, x + 20f, ry + rh / 2f - Fonts.cap(13f) / 2f, 13f, Theme.opaque(Theme.FG));
                    Draw.toggle(c, x + DW - 20f - 42f, ry + (rh - 26f) / 2f, s.anim);
                    break;
                }
                case MODE: {
                    Fonts.draw(c, s.name, x + 20f, ry + rh / 2f - Fonts.cap(13f) / 2f, 13f, Theme.opaque(Theme.FG));
                    s.anim = Anim.step(s.anim, s.mode, 18f, dt);
                    if (segmented(s)) {
                        float tw = segTotal(s), sx = x + DW - 20f - tw, sy = ry + (rh - 28f) / 2f;
                        Draw.rrect(c, sx, sy, tw, 28f, 14f, Theme.argb(Theme.FG, 0.09f));
                        // скользящая плашка выбранного сегмента
                        float selX, selW;
                        // интерполяция между соседними сегментами
                        int lo = Math.max(0, Math.min(s.modes.length - 1, (int) Math.floor(s.anim)));
                        int hi = Math.min(s.modes.length - 1, lo + 1);
                        float fr = s.anim - lo;
                        float xLo = sx + 2f, xHi = sx + 2f;
                        for (int i = 0; i < lo; i++) xLo += segW(s.modes[i]);
                        for (int i = 0; i < hi; i++) xHi += segW(s.modes[i]);
                        selX = xLo + (xHi - xLo) * fr;
                        selW = segW(s.modes[lo]) + (segW(s.modes[hi]) - segW(s.modes[lo])) * fr;
                        Draw.rrect(c, selX, sy + 2f, selW, 24f, 12f, acc);
                        float tx = sx + 2f;
                        for (int i = 0; i < s.modes.length; i++) {
                            float w = segW(s.modes[i]);
                            boolean sel = i == s.mode;
                            Fonts.drawCentered(c, s.modes[i], tx + w / 2f, sy + 14f - Fonts.cap(12f) / 2f, 12f,
                                    sel ? Theme.opaque(Theme.FG) : Theme.muted());
                            tx += w;
                        }
                    } else {
                        String v = s.valueText();
                        float pw = Fonts.width(v, 13f) + 56f;
                        float px = x + DW - 20f - pw, py = ry + (rh - 28f) / 2f;
                        boolean over = in(lx, ly, px, py, pw, 28f);
                        Draw.rrect(c, px, py, pw, 28f, 14f, Theme.argb(Theme.FG, over ? 0.13f : 0.09f));
                        chevron(c, px + 14f, py + 14f, 3.6f, -1, Theme.muted());
                        chevron(c, px + pw - 14f, py + 14f, 3.6f, 1, Theme.muted());
                        Fonts.drawCentered(c, v, px + pw / 2f, py + 14f - Fonts.cap(13f) / 2f, 13f, Theme.opaque(Theme.FG));
                    }
                    break;
                }
                default: {
                    s.anim = Anim.step(s.anim, s.normalized(), 22f, dt);
                    Fonts.draw(c, s.name, x + 20f, ry + 7f, 13f, Theme.opaque(Theme.FG));
                    Fonts.drawRight(c, s.valueText(), x + DW - 20f, ry + 7f, 13f, Theme.muted());
                    float tx = x + 20f, tw = DW - 40f, ty = ry + 31f;
                    Draw.rrect(c, tx, ty, tw, 4f, 2f, Theme.argb(Theme.FG, 0.16f));
                    float fw = Math.max(4f, tw * s.anim);
                    Draw.rrect(c, tx, ty, fw, 4f, 2f, acc);
                    float kx = tx + tw * s.anim;
                    Draw.glow(c, kx - 8f, ty - 6f, 16f, 16f, 8f, 0x000000, 5f, 0.9f);
                    Draw.circle(c, kx, ty + 2f, 8f, Theme.opaque(Theme.FG));
                }
            }
            ry += rh;
        }
        Draw.alpha = saved;
    }

    // =================================================================== ввод

    private static boolean in(float x, float y, float rx, float ry, float rw, float rh) {
        return x >= rx && x <= rx + rw && y >= ry && y <= ry + rh;
    }

    private void switchTab(Category c) {
        if (tab == c) return;
        tab = c;
        scroll = 0f;
        enter = 0f;
        drawerMod = null;
        Compat.uiClick(1.25f);
    }

    private void openDrawer(Module m) {
        if (m.settings.isEmpty()) return;
        drawerMod = (drawerMod == m) ? null : m;
        Compat.uiClick(1.1f);
    }

    private void handleInput(float lx, float ly, boolean pl, boolean pr, boolean down, MinecraftClient mc) {
        if (dragging != null) {
            if (!down) {
                dragging = null;
            } else {
                dragging.setNormalized((lx - (DX + 20f)) / (DW - 40f));
            }
        }
        if (!pl && !pr) return;

        // закрыть
        if (in(lx, ly, W - 58f, 22f, 34f, 34f)) {
            Compat.uiClick(0.9f);
            close();
            return;
        }
        // подвал
        float by = FOOT_Y + 14f;
        float rw = Fonts.width("Reset to Default", 13f) + 34f;
        if (in(lx, ly, W - RPAD - 112f, by, 112f, 38f)) {
            Compat.uiClick(1.3f);
            close();
            return;
        }
        if (in(lx, ly, CX - 8f, by - 2f, rw + 16f, 38f)) {
            for (Module m : ModuleManager.of(tab)) m.reset();
            Compat.uiClick(0.8f);
            return;
        }
        // боковая панель
        for (int i = 0; i < 4; i++) {
            if (in(lx, ly, NAV_X, navY(i), NAV_W, NAV_H)) {
                if (i < 3) {
                    switchTab(cats[i]);
                } else {
                    Compat.uiClick(1.0f);
                    mc.setScreen(new HudEditorScreen(this));
                }
                return;
            }
        }
        // панель настроек
        if (drawerMod != null && drawer > 0.4f) {
            if (in(lx, ly, DX, DY, DW, DH)) {
                drawerClick(lx, ly, pl, pr);
            } else {
                drawerMod = null;
                Compat.uiClick(0.9f);
            }
            return;
        }
        // карточки
        List<Module> list = ModuleManager.of(tab);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float x = CX + (i % 2) * (CARD_W + CGAP);
            float y = cardY(i);
            if (cardVis(y) <= 0.6f || ly < GRID_Y || ly > VIEW_BOTTOM) continue;
            if (!in(lx, ly, x, y, CARD_W, CARD_H)) continue;
            if (pr) {
                openDrawer(m);
            } else if (m.toggleable) {
                float cxp = x + CARD_W - 16f - 42f - 26f;
                boolean chev = !m.settings.isEmpty() && in(lx, ly, cxp - 16f, y + 8f, 32f, CARD_H - 16f);
                if (chev) {
                    openDrawer(m);
                } else {
                    m.enabled = !m.enabled;
                    Compat.uiClick(m.enabled ? 1.35f : 0.8f);
                }
            } else {
                openDrawer(m);
            }
            return;
        }
    }

    private void drawerClick(float lx, float ly, boolean pl, boolean pr) {
        Module m = drawerMod;
        if (m == null) return;
        if (in(lx, ly, DX + DW - 44f, DY + 10f, 34f, 34f)) {
            drawerMod = null;
            Compat.uiClick(0.9f);
            return;
        }
        float ry = DY + 70f;
        for (Setting s : m.settings) {
            float rh = rowH(s);
            if (ly >= ry && ly < ry + rh) {
                switch (s.type) {
                    case BOOL:
                        if (pl) {
                            s.b = !s.b;
                            Compat.uiClick(s.b ? 1.35f : 0.8f);
                        }
                        break;
                    case MODE: {
                        if (segmented(s)) {
                            float tw = segTotal(s), sx = DX + DW - 20f - tw;
                            if (lx >= sx && lx <= sx + tw) {
                                float tx = sx + 2f;
                                for (int i = 0; i < s.modes.length; i++) {
                                    float w = segW(s.modes[i]);
                                    if (lx < tx + w || i == s.modes.length - 1) {
                                        if (s.mode != i) {
                                            s.mode = i;
                                            Compat.uiClick(1.2f);
                                        }
                                        break;
                                    }
                                    tx += w;
                                }
                            }
                        } else {
                            float pw = Fonts.width(s.valueText(), 13f) + 56f;
                            float px = DX + DW - 20f - pw;
                            if (lx >= px - 6f) {
                                int dir = pr ? -1 : (lx < px + pw / 2f ? -1 : 1);
                                s.cycle(dir);
                                Compat.uiClick(1.2f);
                            }
                        }
                        break;
                    }
                    default:
                        if (pl) {
                            dragging = s;
                            s.setNormalized((lx - (DX + 20f)) / (DW - 40f));
                            Compat.uiClick(1.5f);
                        }
                }
                return;
            }
            ry += rh;
        }
    }

    private static String fit(String s, float size, float maxW) {
        if (Fonts.width(s, size) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && Fonts.width(t + "..", size) > maxW) t = t.substring(0, t.length() - 1);
        return t + "..";
    }
}
