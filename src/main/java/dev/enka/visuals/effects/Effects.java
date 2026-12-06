package dev.enka.visuals.effects;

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
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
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
        if (ModuleManager.on("hitparticles")) hitParticles(target);
    }

    private static ParticleEffect hitType(int mode) {
        switch (mode) {
            case 1:
                return ParticleTypes.ENCHANTED_HIT;
            case 2:
                return ParticleTypes.END_ROD;
            case 3:
                return ParticleTypes.FLAME;
            default:
                return ParticleTypes.CRIT;
        }
    }

    private static void hitParticles(LivingEntity t) {
        var m = ModuleManager.get("hitparticles");
        ParticleEffect type = hitType(m.mode("type"));
        int n = (int) m.num("amount");
        float w = t.getWidth();
        for (int i = 0; i < n; i++) {
            double x = t.getX() + (RNG.nextDouble() - 0.5) * w * 1.4;
            double y = t.getBodyY(0.15 + RNG.nextDouble() * 0.8);
            double z = t.getZ() + (RNG.nextDouble() - 0.5) * w * 1.4;
            Compat.particle(type, x, y, z, (RNG.nextDouble() - 0.5) * 0.35, RNG.nextDouble() * 0.25, (RNG.nextDouble() - 0.5) * 0.35);
        }
    }

    // ------------------------------------------------------------------ частицы окружения

    private static void jumpRing(ClientPlayerEntity p) {
        var m = ModuleManager.get("jumprings");
        ParticleEffect type;
        switch (m.mode("type")) {
            case 1:
                type = ParticleTypes.CLOUD;
                break;
            case 2:
                type = ParticleTypes.ELECTRIC_SPARK;
                break;
            default:
                type = ParticleTypes.END_ROD;
        }
        int n = (int) m.num("count");
        double r = m.num("size");
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n;
            double cx = Math.cos(a), cz = Math.sin(a);
            Compat.particle(type, p.getX() + cx * r, p.getY() + 0.06, p.getZ() + cz * r, cx * 0.06, 0.0, cz * 0.06);
        }
    }

    private static void ambient(ClientPlayerEntity p) {
        var m = ModuleManager.get("ambient");
        if (++ambientTick % 2 != 0) return;
        ParticleEffect type;
        double vy;
        switch (m.mode("type")) {
            case 1:
                type = ParticleTypes.ASH;
                vy = 0.0;
                break;
            case 2:
                type = ParticleTypes.SNOWFLAKE;
                vy = -0.02;
                break;
            default:
                type = ParticleTypes.END_ROD;
                vy = 0.01;
        }
        int n = (int) m.num("density");
        for (int i = 0; i < n; i++) {
            double x = p.getX() + (RNG.nextDouble() - 0.5) * 18.0;
            double y = p.getY() - 1.0 + RNG.nextDouble() * 6.0;
            double z = p.getZ() + (RNG.nextDouble() - 0.5) * 18.0;
            Compat.particle(type, x, y, z, (RNG.nextDouble() - 0.5) * 0.01, vy, (RNG.nextDouble() - 0.5) * 0.01);
        }
    }
}
