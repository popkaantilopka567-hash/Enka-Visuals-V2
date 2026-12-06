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
 * Главное меню Enka Visuals. Всё рисуется в "дизайн-единицах" (панель W x H), которые масштабируются
 * под размер окна. Мышь опрашивается через GLFW (см. {@link Input}), поэтому класс не зависит от
 * сигнатур событий мыши, менявшихся в 1.21.x.
 */
public final class MenuScreen extends Screen {
    // ---- геометрия (дизайн-единицы)
    private static final float W = 760f, H = 420f;
    private static final float DOCK_Y = H + 16f, DOCK_H = 44f, TOTAL = H + 16f + DOCK_H + 28f;
    private static final float HEADER_H = 64f, PAD = 28f;
    private static final float CARD_W = (W - PAD * 2f - 14f) / 2f, CARD_H = 52f, GAP = 10f, GRID_Y = 84f;
    private static final float DX = W - 316f, DY = 72f, DW = 304f, DH = H - 72f - 10f;
    private static final float DOCK_BTN = 36f, DOCK_GAP = 8f, DOCK_PAD = 10f;
    private static final String[] DOCK_LABELS = {"Visuals", "HUD", "Utilities", "Edit HUD"};

    private final Category[] cats = Category.values();
    private final Anim.Clock clock = new Anim.Clock();

    private Category tab = Category.VISUALS;
    private float open, enter = 1f, drawer, time;
    private Module drawerMod;
    private Module shownDrawer;
    private final float[] tabAnim = new float[3];
    private float indX = -1f, indW;
    private final float[] dockHover = new float[4];
    private float dockLabel;
    private int dockLabelIdx;
    private Setting dragging;
    private float kLock = -1f;
    private boolean prevL = true, prevR = true;
    private int hoverId = -1;

    // раскладка текущего кадра
    private float k = 1f, ox, oy, gs = 1f, fbW, fbH;
    private final float[] tabX = new float[3], tabW = new float[3];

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
        if (drawerMod != null) shownDrawer = drawerMod;
        if (drawer < 0.01f && drawerMod == null) shownDrawer = null;
        float ease = Anim.easeOut(open);

        gs = (float) mc.getWindow().getScaleFactor();
        fbW = mc.getWindow().getFramebufferWidth();
        fbH = mc.getWindow().getFramebufferHeight();

        float kLive = Math.max(0.4f, Math.min(2.5f, Math.min(0.58f * fbW / W, 0.86f * fbH / TOTAL) * ModuleManager.MENU_SCALE.v));
        if (dragging == ModuleManager.MENU_SCALE) {
            if (kLock < 0f) kLock = k > 0f ? k : kLive;
            k = kLock;
        } else {
            kLock = -1f;
            k = kLive;
        }
        ox = (fbW - W * k) / 2f;
        oy = (fbH - TOTAL * k) / 2f;
        float lx = (mouseX * gs - ox) / k;
        float ly = (mouseY * gs - oy) / k;

        float savedHint = Fonts.scaleHint;
        float savedAlpha = Draw.alpha;
        Fonts.scaleHint = k;
        measureTabs();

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
        ctx.getMatrices().translate(W / 2f, TOTAL / 2f);
        ctx.getMatrices().scale(pop, pop);
        ctx.getMatrices().translate(-W / 2f, -TOTAL / 2f);

        drawPanel(ctx, lx, ly, dt);
        drawDock(ctx, lx, ly, dt);
        ctx.getMatrices().popMatrix();

        Draw.alpha = savedAlpha;
        Fonts.scaleHint = savedHint;
    }

    // =================================================================== фон

    private void drawBackdrop(DrawContext ctx, float ease) {
        if (ModuleManager.on("menublur")) RenderUtil.blurBackdrop(ctx);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);
        Draw.rect(ctx, 0, 0, fbW, fbH, Theme.argb(Theme.BG, 0.62f));
        if (ModuleManager.on("menuglow")) {
            int acc = Theme.accent();
            float sx = (float) Math.sin(time * 0.35f), cy = (float) Math.cos(time * 0.28f);
            Draw.blob(ctx, fbW * 0.22f + sx * fbW * 0.03f, fbH * 0.74f + cy * fbH * 0.03f, fbH * 0.55f, acc, 0.9f);
            Draw.blob(ctx, fbW * 0.80f - sx * fbW * 0.03f, fbH * 0.22f - cy * fbH * 0.03f, fbH * 0.45f, acc, 0.7f);
            // искорки
            for (int i = 0; i < 30; i++) {
                float a = i * 0.6180339f;
                float fx = a - (float) Math.floor(a);
                float spd = 0.25f + ((i * 0.37f) % 1f) * 0.5f;
                float off = ((i * 0.9137f) % 1f);
                float fy = 1f - (((time * 0.03f * spd) + off) % 1f);
                float tw = 0.5f + 0.5f * (float) Math.sin(time * (1.2f + spd * 2f) + i * 1.7f);
                float sz = (2f + (i % 3)) * Math.max(1f, fbH / 1080f);
                Draw.rect(ctx, fx * fbW, fy * fbH, sz, sz, Theme.argb(Theme.accent(), 0.10f + 0.5f * tw * ease));
            }
        }
        // мягкое виньетирование сверху и снизу
        Draw.vgrad(ctx, 0, 0, fbW, fbH * 0.25f, Theme.argb(Theme.BG, 0.55f), Theme.argb(Theme.BG, 0f));
        Draw.vgrad(ctx, 0, fbH * 0.75f, fbW, fbH * 0.25f, Theme.argb(Theme.BG, 0f), Theme.argb(Theme.BG, 0.55f));
        ctx.getMatrices().popMatrix();
    }

    // =================================================================== панель

    private void measureTabs() {
        float x = 72f;
        for (int i = 0; i < cats.length; i++) {
            tabW[i] = Fonts.width(cats[i].label, 15f);
            tabX[i] = x;
            x += tabW[i] + 34f;
        }
    }

    private void drawPanel(DrawContext c, float lx, float ly, float dt) {
        int acc = Theme.opaque(Theme.accent());
        if (ModuleManager.on("menuglow")) Draw.glow(c, 0, 0, W, H, 16f, Theme.accent(), 30f, 0.30f);
        Draw.rrect(c, 0, 0, W, H, 16f, Draw.withAlpha(Theme.tone(0.03f), 0.97f));
        Draw.rrectOutline(c, 0, 0, W, H, 16f, Theme.argb(Theme.FG, 0.08f));

        // ---- шапка
        Draw.iconPulse(c, PAD, 24f, 18f, acc);
        int active = tab.ordinal();
        for (int i = 0; i < cats.length; i++) {
            tabAnim[i] = Anim.step(tabAnim[i], i == active ? 1f : 0f, 14f, dt);
            int col = Theme.lerp(Theme.dim(), Theme.opaque(Theme.FG), tabAnim[i]);
            Fonts.draw(c, cats[i].label, tabX[i], HEADER_H / 2f - Fonts.cap(15f) / 2f, 15f, col);
        }
        if (indX < 0f) {
            indX = tabX[active];
            indW = tabW[active];
        }
        indX = Anim.step(indX, tabX[active], 16f, dt);
        indW = Anim.step(indW, tabW[active], 16f, dt);
        Draw.rrect(c, indX, HEADER_H - 12f, indW, 2.5f, 1.2f, acc);

        MinecraftClient mc = MinecraftClient.getInstance();
        String nick = mc.getSession().getUsername();
        float hx = W - PAD - 30f;
        Draw.head(c, hx, 17f, 30f, nick);
        Draw.circle(c, hx + 30f, 17f + 30f, 5f, Theme.tone(0.03f));
        Draw.circle(c, hx + 30f, 17f + 30f, 3.2f, acc);
        Fonts.drawRight(c, nick, hx - 14f, HEADER_H / 2f - Fonts.cap(13f) / 2f, 13f, Theme.muted());
        Draw.rect(c, 0, HEADER_H, W, 1f, Theme.argb(Theme.FG, 0.06f));

        // ---- карточки
        List<Module> list = ModuleManager.of(tab);
        boolean blocked = drawerMod != null && drawer > 0.4f && in(lx, ly, DX, DY, DW, DH);
        int newHover = -1;
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float x = PAD + (i % 2) * (CARD_W + 14f);
            float y = GRID_Y + (i / 2) * (CARD_H + GAP);
            float t = Anim.easeOut(Anim.clamp01(enter * 1.6f - i * 0.12f));
            float dy = (1f - t) * 10f;
            boolean hov = !blocked && in(lx, ly, x, y, CARD_W, CARD_H);
            if (hov) newHover = i;
            m.hoverAnim = Anim.step(m.hoverAnim, hov ? 1f : 0f, 16f, dt);
            float saved = Draw.alpha;
            Draw.alpha = saved * t;
            drawCard(c, m, x, y + dy, hov, lx, ly);
            Draw.alpha = saved;
        }
        if (newHover != hoverId) {
            if (newHover >= 0) Compat.uiClick(1.9f);
            hoverId = newHover;
        }

        drawDrawer(c, lx, ly, dt);
    }

    private void drawCard(DrawContext c, Module m, float x, float y, boolean hov, float lx, float ly) {
        float h = m.hoverAnim;
        float on = m.toggleable ? m.toggleAnim : 1f;
        int bg = Theme.lerp(Theme.tone(0.05f), Theme.tone(0.09f), h);
        Draw.rrect(c, x, y, CARD_W, CARD_H, 12f, bg);
        Draw.rrectOutline(c, x, y, CARD_W, CARD_H, 12f, Theme.lerp(Theme.argb(Theme.FG, 0.05f), Theme.argb(Theme.accent(), 0.45f), h));
        if (m.toggleable && on > 0.02f) {
            // акцентная полоска слева у включённых модулей
            Draw.rrect(c, x + 8f, y + CARD_H / 2f - 9f * on, 2.5f, 18f * on, 1.2f, Theme.opaque(Theme.accent()));
        }
        int nameCol = m.toggleable ? Theme.lerp(Theme.dim(), Theme.opaque(Theme.FG), on) : Theme.opaque(Theme.FG);
        nameCol = Theme.lerp(nameCol, Theme.opaque(Theme.FG), h * 0.5f);
        Fonts.draw(c, m.name, x + 22f, y + CARD_H / 2f - Fonts.cap(15f) / 2f, 15f, nameCol);

        boolean hasSettings = !m.settings.isEmpty();
        if (m.toggleable) {
            Draw.toggle(c, x + CARD_W - 20f - 34f, y + (CARD_H - 18f) / 2f, m.toggleAnim);
            if (hasSettings) {
                float dxc = x + CARD_W - 84f, dyc = y + CARD_H / 2f;
                boolean overDots = hov && in(lx, ly, dxc - 22f, y + 8f, 44f, CARD_H - 16f);
                Draw.dots(c, dxc, dyc, overDots ? Theme.opaque(Theme.FG) : Theme.lerp(Theme.dim(), Theme.muted(), h));
            }
        } else {
            float dxc = x + CARD_W - 30f, dyc = y + CARD_H / 2f;
            Draw.dots(c, dxc, dyc, Theme.lerp(Theme.dim(), Theme.muted(), h));
            if (hasSettings) {
                Fonts.drawRight(c, m.settings.get(0).valueText(), x + CARD_W - 56f, y + CARD_H / 2f - Fonts.cap(13f) / 2f, 13f, Theme.opaque(Theme.accent()));
            }
        }
    }

    // =================================================================== панель настроек

    private static float rowH(Setting s) {
        return s.type == Setting.Type.SLIDER ? 40f : 32f;
    }

    private void drawDrawer(DrawContext c, float lx, float ly, float dt) {
        if (shownDrawer == null) return;
        Module m = shownDrawer;
        float t = Anim.easeOut(drawer);
        float saved = Draw.alpha;
        Draw.alpha = saved * t;
        float x = DX + (1f - t) * 36f;
        float y = DY;

        Draw.glow(c, x, y, DW, DH, 14f, Theme.BG, 22f, 0.9f);
        Draw.rrect(c, x, y, DW, DH, 14f, Theme.tone(0.075f));
        Draw.rrectOutline(c, x, y, DW, DH, 14f, Theme.argb(Theme.FG, 0.10f));

        Fonts.draw(c, m.name, x + 20f, y + 20f - Fonts.cap(17f) / 2f, 17f, Theme.opaque(Theme.FG));
        boolean overClose = in(lx, ly, x + DW - 42f, y + 8f, 32f, 28f);
        Draw.iconClose(c, x + DW - 34f, y + 14f, 10f, overClose ? Theme.opaque(Theme.FG) : Theme.muted());
        Fonts.draw(c, fit(m.desc, 11f, DW - 40f), x + 20f, y + 40f, 11f, Theme.muted());
        Draw.rect(c, x + 20f, y + 60f, DW - 40f, 1f, Theme.argb(Theme.FG, 0.08f));

        float ry = y + 70f;
        for (Setting s : m.settings) {
            float rh = rowH(s);
            switch (s.type) {
                case BOOL: {
                    s.anim = Anim.step(s.anim, s.b ? 1f : 0f, 16f, dt);
                    Fonts.draw(c, s.name, x + 20f, ry + rh / 2f - Fonts.cap(13f) / 2f, 13f, Theme.opaque(Theme.FG));
                    Draw.toggle(c, x + DW - 20f - 34f, ry + (rh - 18f) / 2f, s.anim);
                    break;
                }
                case MODE: {
                    Fonts.draw(c, s.name, x + 20f, ry + rh / 2f - Fonts.cap(13f) / 2f, 13f, Theme.opaque(Theme.FG));
                    String v = s.valueText();
                    float pw = Fonts.width(v, 13f) + 44f;
                    float px = x + DW - 20f - pw;
                    boolean over = in(lx, ly, px, ry + 3f, pw, rh - 6f);
                    Draw.rrect(c, px, ry + 4f, pw, rh - 8f, 9f, over ? Theme.tone(0.19f) : Theme.tone(0.14f));
                    Fonts.draw(c, "<", px + 10f, ry + rh / 2f - Fonts.cap(12f) / 2f, 12f, Theme.muted());
                    Fonts.draw(c, ">", px + pw - 10f - Fonts.width(">", 12f), ry + rh / 2f - Fonts.cap(12f) / 2f, 12f, Theme.muted());
                    Fonts.drawCentered(c, v, px + pw / 2f, ry + rh / 2f - Fonts.cap(13f) / 2f, 13f, Theme.opaque(Theme.accent()));
                    break;
                }
                default: {
                    s.anim = Anim.step(s.anim, s.normalized(), 22f, dt);
                    Fonts.draw(c, s.name, x + 20f, ry + 7f, 13f, Theme.opaque(Theme.FG));
                    Fonts.drawRight(c, s.valueText(), x + DW - 20f, ry + 7f, 13f, Theme.opaque(Theme.accent()));
                    float tx = x + 20f, tw = DW - 40f, ty = ry + 28f;
                    Draw.rrect(c, tx, ty, tw, 5f, 2.5f, Theme.tone(0.16f));
                    float fw = Math.max(5f, tw * s.anim);
                    Draw.rrect(c, tx, ty, fw, 5f, 2.5f, Theme.opaque(Theme.accent()));
                    Draw.circle(c, tx + tw * s.anim, ty + 2.5f, 7f, Theme.argb(Theme.accent(), 0.20f));
                    Draw.circle(c, tx + tw * s.anim, ty + 2.5f, 4.5f, Theme.opaque(Theme.FG));
                }
            }
            ry += rh;
        }
        Draw.alpha = saved;
    }

    // =================================================================== док

    private float dockX0() {
        float total = 4 * DOCK_BTN + 3 * DOCK_GAP + DOCK_PAD * 2f;
        return (W - total) / 2f;
    }

    private float dockBtnX(int i) {
        return dockX0() + DOCK_PAD + i * (DOCK_BTN + DOCK_GAP);
    }

    private void drawDock(DrawContext c, float lx, float ly, float dt) {
        float total = 4 * DOCK_BTN + 3 * DOCK_GAP + DOCK_PAD * 2f;
        float x0 = dockX0();
        Draw.rrect(c, x0, DOCK_Y, total, DOCK_H, 16f, Draw.withAlpha(Theme.tone(0.03f), 0.97f));
        Draw.rrectOutline(c, x0, DOCK_Y, total, DOCK_H, 16f, Theme.argb(Theme.FG, 0.08f));
        int hovered = -1;
        for (int i = 0; i < 4; i++) {
            float bx = dockBtnX(i), by = DOCK_Y + (DOCK_H - DOCK_BTN) / 2f;
            boolean over = in(lx, ly, bx, by, DOCK_BTN, DOCK_BTN);
            if (over) hovered = i;
            dockHover[i] = Anim.step(dockHover[i], over ? 1f : 0f, 16f, dt);
            boolean act = i < 3 && cats[i] == tab;
            int bg = act ? Theme.opaque(Theme.accent()) : Theme.lerp(Theme.argb(Theme.FG, 0f), Theme.argb(Theme.FG, 0.10f), dockHover[i]);
            Draw.rrect(c, bx, by, DOCK_BTN, DOCK_BTN, 11f, bg);
            int ic = act ? Theme.opaque(Theme.BG) : Theme.lerp(Theme.muted(), Theme.opaque(Theme.FG), dockHover[i]);
            float ix = bx + (DOCK_BTN - 18f) / 2f, iy = by + (DOCK_BTN - 18f) / 2f;
            switch (i) {
                case 0:
                    Draw.iconSliders(c, ix, iy, 18f, ic);
                    break;
                case 1:
                    Draw.iconGrid(c, ix, iy, 18f, ic);
                    break;
                case 2:
                    Draw.iconGear(c, ix, iy, 18f, ic);
                    break;
                default:
                    Draw.iconMove(c, ix, iy, 18f, ic);
            }
        }
        if (hovered >= 0) dockLabelIdx = hovered;
        dockLabel = Anim.step(dockLabel, hovered >= 0 ? 1f : 0f, 14f, dt);
        float saved = Draw.alpha;
        Draw.alpha = saved * dockLabel;
        Fonts.drawCentered(c, DOCK_LABELS[dockLabelIdx], W / 2f, DOCK_Y + DOCK_H + 10f, 12f, Theme.muted());
        Draw.alpha = saved;
    }

    // =================================================================== ввод

    private static boolean in(float x, float y, float rx, float ry, float rw, float rh) {
        return x >= rx && x <= rx + rw && y >= ry && y <= ry + rh;
    }

    private void switchTab(Category c) {
        if (tab == c) return;
        tab = c;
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

        // док
        for (int i = 0; i < 4; i++) {
            float by = DOCK_Y + (DOCK_H - DOCK_BTN) / 2f;
            if (in(lx, ly, dockBtnX(i), by, DOCK_BTN, DOCK_BTN)) {
                if (i < 3) {
                    switchTab(cats[i]);
                } else {
                    Compat.uiClick(1.0f);
                    mc.setScreen(new HudEditorScreen(this));
                }
                return;
            }
        }
        // вкладки в шапке
        for (int i = 0; i < cats.length; i++) {
            if (in(lx, ly, tabX[i] - 10f, 10f, tabW[i] + 20f, 44f)) {
                switchTab(cats[i]);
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
            float x = PAD + (i % 2) * (CARD_W + 14f);
            float y = GRID_Y + (i / 2) * (CARD_H + GAP);
            if (!in(lx, ly, x, y, CARD_W, CARD_H)) continue;
            if (pr) {
                openDrawer(m);
            } else if (m.toggleable) {
                boolean dots = !m.settings.isEmpty() && in(lx, ly, x + CARD_W - 106f, y + 8f, 44f, CARD_H - 16f);
                if (dots) {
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
        if (in(lx, ly, DX + DW - 42f, DY + 8f, 32f, 28f)) {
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
                        float pw = Fonts.width(s.valueText(), 13f) + 44f;
                        float px = DX + DW - 20f - pw;
                        if (lx >= px - 6f) {
                            int dir = pr ? -1 : (lx < px + pw / 2f ? -1 : 1);
                            s.cycle(dir);
                            Compat.uiClick(1.2f);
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
