package dev.enka.visuals.ui;

import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.util.Compat;
import dev.enka.visuals.util.Input;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.realms.gui.screen.RealmsMainScreen;
import net.minecraft.text.Text;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Главное меню Enka Visuals: mesh gradient на чёрном фоне (цвета от акцента), приветствие вместо логотипа
 * Minecraft и кнопки-"пилюли" в стиле меню визуалов. Заменяет ванильный TitleScreen (см. MinecraftClientMixin).
 */
public final class EnkaTitleScreen extends Screen {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru"));

    private final Anim.Clock clock = new Anim.Clock();
    private float enter;
    private final float[] hover = new float[7];
    private int hoverId = -1;
    private boolean prevL = true;

    public EnkaTitleScreen() {
        super(Text.literal("Enka"));
    }

    @Override
    protected void init() {
        prevL = true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // фон рисуется в render
    }

    private record Btn(int id, String label, float x, float y, float w, float h, boolean primary) {
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float dt = clock.dt();
        ModuleManager.stepAnims();
        enter = Anim.step(enter, 1f, 3.5f, dt);
        float e = Anim.easeOut(enter);

        float gs = (float) mc.getWindow().getScaleFactor();
        float fbW = mc.getWindow().getFramebufferWidth();
        float fbH = mc.getWindow().getFramebufferHeight();
        float u = Math.max(0.55f, fbH / 1080f);
        float mx = mouseX * gs, my = mouseY * gs;

        float savedAlpha = Draw.alpha;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);

        // ---- фон
        Draw.alpha = 1f;
        Draw.rect(ctx, 0, 0, fbW, fbH, 0xFF000000);
        Draw.alpha = e;
        MeshGradient.draw(ctx, 0, 0, fbW, fbH);

        // ---- приветствие
        String name = mc.getSession() != null ? mc.getSession().getUsername() : "Player";
        String hello = "Привет, " + name + "!";
        float hs = 66f * u;
        float cy = fbH * 0.30f + (1f - e) * 24f * u;
        Fonts.drawCentered(ctx, hello, fbW / 2f, cy, hs, Theme.opaque(Theme.FG));
        LocalDateTime now = LocalDateTime.now();
        String sub = now.format(CLOCK) + "  ·  " + now.format(DATE);
        Fonts.drawCentered(ctx, sub, fbW / 2f, cy + Fonts.cap(hs) + 22f * u, 18f * u, Theme.argb(Theme.GREY, 0.7f));

        // ---- кнопки
        float bw = 400f * u, bh = 52f * u, gap = 12f * u;
        float bx = (fbW - bw) / 2f, by = fbH * 0.47f + (1f - e) * 40f * u;
        float half = (bw - gap) / 2f;
        Btn[] btns = {
                new Btn(0, Text.translatable("menu.singleplayer").getString(), bx, by, bw, bh, true),
                new Btn(1, Text.translatable("menu.multiplayer").getString(), bx, by + (bh + gap), bw, bh, false),
                new Btn(2, Text.translatable("menu.online").getString(), bx, by + 2 * (bh + gap), bw, bh, false),
                new Btn(3, Text.translatable("menu.options").getString().replace("...", "").replace("…", ""), bx, by + 3 * (bh + gap), half, bh, false),
                new Btn(4, Text.translatable("menu.quit").getString(), bx + half + gap, by + 3 * (bh + gap), half, bh, false),
                new Btn(5, "Enka Visuals", fbW - 24f * u - 170f * u, fbH - 24f * u - 40f * u, 170f * u, 40f * u, false)
        };

        int newHover = -1;
        for (Btn b : btns) {
            boolean over = mx >= b.x && mx <= b.x + b.w && my >= b.y && my <= b.y + b.h;
            if (over) newHover = b.id;
            hover[b.id] = Anim.step(hover[b.id], over ? 1f : 0f, 14f, dt);
            drawButton(ctx, b, hover[b.id], u, e);
        }
        if (newHover != hoverId) {
            if (newHover >= 0) Compat.uiClick(1.9f);
            hoverId = newHover;
        }

        // ---- подвал
        Draw.alpha = e;
        Fonts.draw(ctx, "Minecraft " + mcVersion() + "  ·  Enka Visuals", 24f * u, fbH - 24f * u - Fonts.cap(13f * u), 13f * u,
                Theme.argb(Theme.GREY, 0.55f));

        ctx.getMatrices().popMatrix();
        Draw.alpha = savedAlpha;

        boolean l = Input.mouse(0);
        boolean pressed = l && !prevL;
        prevL = l;
        if (pressed && newHover >= 0) click(mc, newHover);
    }

    private static String mcVersion() {
        return FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    private void drawButton(DrawContext ctx, Btn b, float h, float u, float e) {
        Draw.alpha = e;
        float r = b.h / 2f;
        int acc = Theme.opaque(Theme.accent());
        if (h > 0.01f) Draw.glow(ctx, b.x, b.y, b.w, b.h, r, Theme.accent(), 18f * u, 0.55f * h);
        if (b.primary) {
            Draw.rrect(ctx, b.x, b.y, b.w, b.h, r, Theme.lerp(acc, Theme.opaque(0xFFFFFF), 0.12f * h));
        } else {
            // "стекло": полупрозрачная белая заливка + тонкая рамка
            Draw.rrect(ctx, b.x, b.y, b.w, b.h, r, Theme.argb(0xFFFFFF, 0.08f + 0.08f * h));
            Draw.rrectOutline(ctx, b.x, b.y, b.w, b.h, r, Theme.argb(0xFFFFFF, 0.14f + 0.16f * h));
        }
        float fs = (b.id == 5 ? 14f : 17f) * u;
        Fonts.drawCentered(ctx, b.label, b.x + b.w / 2f, b.y + (b.h - Fonts.cap(fs)) / 2f, fs, Theme.opaque(Theme.FG));
    }

    private void click(MinecraftClient mc, int id) {
        Compat.uiClick(1.25f);
        switch (id) {
            case 0 -> mc.setScreen(new SelectWorldScreen(this));
            case 1 -> mc.setScreen(new MultiplayerScreen(this));
            case 2 -> mc.setScreen(new RealmsMainScreen(this));
            case 3 -> mc.setScreen(new OptionsScreen(this, mc.options));
            case 4 -> mc.scheduleStop();
            case 5 -> mc.setScreen(new MenuScreen());
            default -> {
            }
        }
    }
}
