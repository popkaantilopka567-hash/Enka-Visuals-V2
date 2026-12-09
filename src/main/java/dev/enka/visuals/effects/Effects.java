package dev.enka.visuals.effects;

import dev.enka.visuals.fx.WorldFx;
import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.ui.MenuScreen;
import dev.enka.visuals.util.Compat;
import dev.enka.visuals.util.Input;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.Random;

/**
 * Игровая логика эффектов. Всё строго клиентское и косметическое: частицы, звуки и цифры для HUD.
 * Мод ничего не отправляет на сервер, не меняет ввод игрока и не показывает скрытую информацию.
 */
public final class Effects {
    /** Красная вспышка по краям при получении урона, 0..1 (затухает в Overlays). */
    public static float flash;
    public static int combo;
    public static long lastHitMs;
    public static float lastReach;
    public static long lastReachMs;

    private static final ArrayDeque<Long> LMB = new ArrayDeque<>();
    private static final ArrayDeque<Long> RMB = new ArrayDeque<>();
    private static final Random RNG = new Random();

    private static boolean wasL, wasR, wasGround = true, wasMenuKey;
    private static int lastHurt;
    private static int ambientTick;

    private Effects() {
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Effects::tick);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(dev.enka.visuals.fx.FullBright::restore);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            onAttack(player, world, entity, hit);
            return ActionResult.PASS;
        });
    }

    // ------------------------------------------------------------------ CPS

    public static int cps(boolean right) {
        ArrayDeque<Long> q = right ? RMB : LMB;
        trim(q);
        return q.size();
    }

    private static void trim(ArrayDeque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000L) q.pollFirst();
    }

    // ------------------------------------------------------------------ тик

    private static void tick(MinecraftClient mc) {
        pollMenuKey(mc);
        dev.enka.visuals.fx.HitColor.tick();
        dev.enka.visuals.fx.FullBright.tick(mc);

        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            combo = 0;
            flash = 0f;
            lastHurt = 0;
            wasGround = true;
            return;
        }

        if (mc.currentScreen == null) {
            boolean l = Input.mouse(0), r = Input.mouse(1);
            long now = System.currentTimeMillis();
            if (l && !wasL) LMB.addLast(now);
            if (r && !wasR) RMB.addLast(now);
            wasL = l;
            wasR = r;
        }
        trim(LMB);
        trim(RMB);

        // получили урон: вспышка и сброс комбо
        if (p.hurtTime > 0 && lastHurt == 0) {
            flash = 1f;
            combo = 0;
        }
        lastHurt = p.hurtTime;
        if (combo > 0 && System.currentTimeMillis() - lastHitMs > 3500L) combo = 0;

        // прыжок
        boolean ground = p.isOnGround();
        if (wasGround && !ground && p.getVelocity().y > 0.1 && ModuleManager.on("jumprings")) jumpRing(p);
        wasGround = ground;

        if (ModuleManager.on("ambient")) ambient(p);
    }

    private static void pollMenuKey(MinecraftClient mc) {
        boolean down = Input.key(Input.MENU_KEY_CODES[ModuleManager.MENU_KEY.mode]);
        if (down && !wasMenuKey) {
            if (mc.currentScreen == null) {
                mc.setScreen(new MenuScreen());
            } else if (mc.currentScreen instanceof MenuScreen) {
                mc.currentScreen.close();
            }
        }
        wasMenuKey = down;
    }

    // ------------------------------------------------------------------ удар

    private static void onAttack(PlayerEntity player, World world, Entity entity, EntityHitResult hit) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!world.isClient() || player != mc.player) return;
        if (!(entity instanceof LivingEntity target) || !target.isAlive()) return;
        // цель в "неуязвимости" после прошлого удара: считаем такой удар промахом по эффектам
        if (target.hurtTime > 0) return;

        long now = System.currentTimeMillis();
        combo++;
        lastHitMs = now;
        lastReach = (float) (hit != null ? player.getEyePos().distanceTo(hit.getPos()) : player.distanceTo(entity));
        lastReachMs = now;

        if (ModuleManager.on("hitsound")) {
            var m = ModuleManager.get("hitsound");
            Compat.sound(Compat.hitSound(m.mode("sound")), m.num("volume"), m.num("pitch"));
        }
        if (ModuleManager.on("hitparticles")) WorldFx.hit(target);
        if (ModuleManager.on("hitanim")) WorldFx.hitAnim(target);
        if (ModuleManager.on("targetmark")) WorldFx.markTarget(target);
    }

    // ------------------------------------------------------------------ частицы окружения

    private static void jumpRing(ClientPlayerEntity p) {
        WorldFx.ring(p.getX(), p.getY(), p.getZ());
    }

    private static void ambient(ClientPlayerEntity p) {
        if (++ambientTick % 3 != 0) return;
        WorldFx.ambient(p.getX(), p.getY(), p.getZ());
    }
}
