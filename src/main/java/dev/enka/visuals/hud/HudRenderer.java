package dev.enka.visuals.hud;

import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.ui.Anim;
import dev.enka.visuals.ui.Draw;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.List;

/** Регистрация и отрисовка HUD Enka. Весь HUD рисуется в пикселях кадра (матрица делится на guiScale). */
public final class HudRenderer {
    private static final List<Widget> WIDGETS = HudWidgets.create();
    private static final Anim.Clock CLOCK = new Anim.Clock();

    private HudRenderer() {
    }

    public static List<Widget> widgets() {
        return WIDGETS;
    }

    public static void init() {
        // мировые эффекты из текстур Enka Assets
        HudElementRegistry.addFirst(Identifier.of("enkavisuals", "worldfx"), (ctx, tc) -> dev.enka.visuals.fx.WorldFx.render(ctx));
        // подложка (вспышки по краям) под всем HUD
        HudElementRegistry.addFirst(Identifier.of("enkavisuals", "overlays"), (ctx, tc) -> Overlays.edges(ctx));
        // собственный HUD поверх ванильного
        HudElementRegistry.addLast(Identifier.of("enkavisuals", "widgets"), (ctx, tc) -> render(ctx));
        // прицел и эффекты ванили заменяются только пока включён соответствующий модуль
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, orig -> (ctx, tc) -> {
            if (ModuleManager.on("crosshair")) Overlays.crosshair(ctx);
            else orig.render(ctx, tc);
        });
        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, orig -> (ctx, tc) -> {
            if (!(ModuleManager.on("rendertweaks") && ModuleManager.get("rendertweaks").bool("bossbar"))) orig.render(ctx, tc);
        });
        HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, orig -> (ctx, tc) -> {
            if (!ModuleManager.on("potions")) orig.render(ctx, tc);
        });
    }

    /** Масштаб HUD относительно Full HD с учётом настройки. */
    public static float scale(float fbH) {
        float k = Math.max(0.6f, Math.min(2.4f, fbH / 1080f));
        return k * ModuleManager.HUD_SCALE.v;
    }

    private static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        if (mc.currentScreen instanceof HudEditorScreen) return;
        float dt = CLOCK.dt();
        ModuleManager.stepAnims();
        frameAll(ctx, false, dt);
    }

    /** Рисует все виджеты. Используется и HUD-ом, и редактором. */
    public static void frameAll(DrawContext ctx, boolean editing, float dt) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float gs = (float) mc.getWindow().getScaleFactor();
        float fbW = mc.getWindow().getFramebufferWidth();
        float fbH = mc.getWindow().getFramebufferHeight();
        float s = scale(fbH);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);
        float saved = Draw.alpha;
        Draw.alpha = 1f;
        for (Widget w : WIDGETS) w.frame(ctx, fbW, fbH, s, editing, dt);
        Draw.alpha = saved;
        ctx.getMatrices().popMatrix();
    }
}
