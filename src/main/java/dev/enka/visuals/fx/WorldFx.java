package dev.enka.visuals.fx;

import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.render.Pipelines;
import dev.enka.visuals.ui.Draw;
import dev.enka.visuals.ui.Theme;
import dev.enka.visuals.util.Compat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.Random;

/**
 * Мировые эффекты из текстур Enka Assets. Спрайты проецируются в экран по камере и рисуются
 * через GUI-пайплайн (без миксинов и без регистрации частиц). Всё косметическое и клиентское.
 */
public final class WorldFx {
    public static final String[] HIT_TEX = {"dingbats_371", "dingbats_490", "dingbats_279"};
    public static final String[] RING_TEX = {"impact_18", "impact_3", "target_13", "target_17", "target_20", "target_6"};
    public static final String[] AMBIENT_TEX = {"dingbats_489", "dingbats_474", "dingbats_379", "dingbats_493", "shape_star_16", "shape_star_3"};
    public static final String[] TARGET_TEX = {"spiral_18", "spiral_27", "spiral_39"};
    public static final String[] TARGET_STYLES = {"Spiral", "Petals", "Burst", "Circle", "Orbit", "Ghost"};

    private static final int MAX = 450;
    private static final Random RNG = new Random();
    private static final ArrayList<Fx> LIST = new ArrayList<>();
    private static long lastNs;

    // маркер цели
    private static LivingEntity markTarget;
    private static long markHitMs;
    private static float markAlpha;
    private static Vec3d markPos;
    private static float markAge;

    // анимации попадания
    private static final ArrayList<Hit> HITS = new ArrayList<>();

    private WorldFx() {
    }

    private static final class Hit {
        double x, y, z;
        float age, life, angle;
        int style;
    }

    private static final class Fx {
        Identifier tex;
        double x, y, z, vx, vy, vz, gravity, drag;
        float age, life, size0, size1, rot, spin, alphaMax;
        boolean flat;
        boolean fadeNear;
    }

    private static final java.util.HashMap<String, Identifier> IDS = new java.util.HashMap<>();

    private static Identifier id(String n) {
        return IDS.computeIfAbsent(n, k -> Identifier.of("enkavisuals", "textures/fx/" + k + ".png"));
    }

    // ------------------------------------------------------------------ спавн

    public static void hit(LivingEntity t) {
        Module m = ModuleManager.get("hitparticles");
        String tex = HIT_TEX[Math.min(m.mode("type"), HIT_TEX.length - 1)];
        int n = (int) m.num("amount");
        float size = m.num("size");
        float w = t.getWidth();
        for (int i = 0; i < n && LIST.size() < MAX; i++) {
            Fx f = new Fx();
            f.tex = id(tex);
            f.x = t.getX() + (RNG.nextDouble() - 0.5) * w;
            f.y = t.getBodyY(0.2 + RNG.nextDouble() * 0.7);
            f.z = t.getZ() + (RNG.nextDouble() - 0.5) * w;
            double a = RNG.nextDouble() * Math.PI * 2;
            double sp = 0.8 + RNG.nextDouble() * 1.6;
            f.vx = Math.cos(a) * sp;
            f.vz = Math.sin(a) * sp;
            f.vy = 0.8 + RNG.nextDouble() * 1.6;
            f.gravity = 3.2;
            f.drag = 2.2;
            f.life = 0.55f + RNG.nextFloat() * 0.35f;
            f.size0 = size * (0.7f + RNG.nextFloat() * 0.6f);
            f.size1 = 0f;
            f.rot = RNG.nextFloat() * 6.28f;
            f.spin = (RNG.nextFloat() - 0.5f) * 8f;
            f.alphaMax = 1f;
            LIST.add(f);
        }
    }

    public static void ring(double px, double py, double pz) {
        Module m = ModuleManager.get("jumprings");
        String tex = RING_TEX[Math.min(m.mode("type"), RING_TEX.length - 1)];
        if (LIST.size() >= MAX) return;
        Fx f = new Fx();
        f.tex = id(tex);
        f.x = px;
        f.y = py + 0.03;
        f.z = pz;
        f.flat = true;
        f.life = 0.75f;
        f.size0 = m.num("size") * 0.35f;
        f.size1 = m.num("size") * 1.15f;
        f.rot = RNG.nextFloat() * 6.28f;
        f.spin = (RNG.nextBoolean() ? 1 : -1) * (0.8f + RNG.nextFloat());
        f.alphaMax = m.num("opacity") / 100f;
        LIST.add(f);
    }

    public static void ambient(double px, double py, double pz) {
        Module m = ModuleManager.get("ambient");
        int type = Math.min(m.mode("type"), AMBIENT_TEX.length - 1);
        int n = (int) m.num("density");
        float size = m.num("size");
        MinecraftClient mc = MinecraftClient.getInstance();
        for (int i = 0; i < n && LIST.size() < MAX; i++) {
            double x = px + (RNG.nextDouble() - 0.5) * 16.0;
            double y = py - 0.5 + RNG.nextDouble() * 5.0;
            double z = pz + (RNG.nextDouble() - 0.5) * 16.0;
            if (!mc.world.getBlockState(BlockPos.ofFloored(x, y, z)).isAir()) continue;
            Fx f = new Fx();
            f.tex = id(AMBIENT_TEX[type]);
            f.x = x;
            f.y = y;
            f.z = z;
            boolean falls = type == 1 || type == 3;
            f.vx = (RNG.nextDouble() - 0.5) * 0.25;
            f.vz = (RNG.nextDouble() - 0.5) * 0.25;
            f.vy = falls ? -0.25 - RNG.nextDouble() * 0.2 : 0.05 + RNG.nextDouble() * 0.15;
            f.drag = 0.0;
            f.life = 3.5f + RNG.nextFloat() * 3f;
            f.size0 = f.size1 = size * (0.5f + RNG.nextFloat() * 0.8f);
            f.rot = RNG.nextFloat() * 6.28f;
            f.spin = (RNG.nextFloat() - 0.5f) * 2f;
            f.alphaMax = 0.85f;
            f.fadeNear = true;
            LIST.add(f);
        }
    }

    public static void hitAnim(LivingEntity t) {
        Module m = ModuleManager.get("hitanim");
        if (HITS.size() > 12) HITS.remove(0);
        Hit h = new Hit();
        h.x = t.getX();
        h.y = t.getBodyY(0.55);
        h.z = t.getZ();
        h.style = m.mode("style");
        h.life = h.style == 3 ? 0.30f : 0.50f;
        h.angle = RNG.nextFloat() * 3.14159f;
        HITS.add(h);
    }

    public static void markTarget(LivingEntity t) {
        markTarget = t;
        markHitMs = System.currentTimeMillis();
    }

    // ------------------------------------------------------------------ отрисовка

    public static void clear() {
        LIST.clear();
        HITS.clear();
        markTarget = null;
        TRAIL.clear();
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) {
            clear();
            return;
        }
        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;

        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = Compat.cameraPos(cam);
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        double cyw = Math.cos(yaw), syw = Math.sin(yaw), cpt = Math.cos(pitch), spt = Math.sin(pitch);
        Vec3d fwd = new Vec3d(-syw * cpt, -spt, cyw * cpt);
        Vec3d right = new Vec3d(-cyw, 0, -syw);
        Vec3d up = right.crossProduct(fwd);

        float gs = (float) mc.getWindow().getScaleFactor();
        float fbW = mc.getWindow().getFramebufferWidth();
        float fbH = mc.getWindow().getFramebufferHeight();
        double fov = Math.toRadians(mc.options.getFov().getValue());
        float focal = (float) (fbH * 0.5 / Math.tan(fov * 0.5));
        Proj pr = new Proj(cp, fwd, right, up, fbW * 0.5f, fbH * 0.5f, focal, AspectRatio.factor());
        float td = Compat.tickDelta();

        int accent = Theme.accent() & 0xFFFFFF;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1f / gs, 1f / gs);

        for (int i = LIST.size() - 1; i >= 0; i--) {
            Fx f = LIST.get(i);
            f.age += dt;
            if (f.age >= f.life) {
                LIST.remove(i);
                continue;
            }
            if (f.drag > 0) {
                double k = Math.max(0, 1 - f.drag * dt);
                f.vx *= k;
                f.vz *= k;
                f.vy *= k;
            }
            f.vy -= f.gravity * dt;
            f.x += f.vx * dt;
            f.y += f.vy * dt;
            f.z += f.vz * dt;
            f.rot += f.spin * dt;

            float t = f.age / f.life;
            float size;
            float alpha;
            if (f.flat) {
                float e = 1f - (1f - t) * (1f - t) * (1f - t);
                size = f.size0 + (f.size1 - f.size0) * e;
                alpha = (1f - t) * Math.min(1f, t * 12f);
            } else {
                size = f.size0 + (f.size1 - f.size0) * t;
                alpha = Math.min(1f, t * 8f) * Math.min(1f, (1f - t) * 3f);
                if (f.fadeNear) {
                    double d = Math.sqrt((f.x - cp.x) * (f.x - cp.x) + (f.y - cp.y) * (f.y - cp.y) + (f.z - cp.z) * (f.z - cp.z));
                    alpha *= (float) Math.max(0, Math.min(1, (9.0 - d) / 4.0)) * (float) Math.min(1, d / 1.2);
                }
            }
            sprite(ctx, pr, f.tex, f.x, f.y, f.z, size, f.rot, f.flat, accent, alpha * f.alphaMax);
        }

        if (ModuleManager.on("hitanim")) renderHits(ctx, pr, dt, accent, fbH);
        else HITS.clear();

        if (ModuleManager.on("hitbox")) renderHitboxes(ctx, pr, td, accent, fbH);
        if (ModuleManager.on("trails")) renderTrail(ctx, pr, dt, td, accent, fbH);
        else TRAIL.clear();
        if (ModuleManager.on("chinahat")) renderChinaHat(ctx, pr, td, accent, fbH);
        if (ModuleManager.on("nimbus")) renderNimbus(ctx, pr, td, accent, fbH);
        cosmeticTime += dt;

        if (ModuleManager.on("targetmark")) renderMark(ctx, pr, dt, accent);
        else markAlpha = 0f;

        ctx.getMatrices().popMatrix();
    }

    // ------------------------------------------------------------------ анимации попадания

    private static void renderHits(DrawContext ctx, Proj pr, float dt, int accent, float fbH) {
        Module m = ModuleManager.get("hitanim");
        float size = m.num("size");
        float op = m.num("opacity") / 100f;
        float u = fbH / 1080f;
        boolean bloom = ModuleManager.on("bloom");
        float bloomK = bloom ? ModuleManager.get("bloom").num("strength") / 100f : 0f;
        for (int i = HITS.size() - 1; i >= 0; i--) {
            Hit hit = HITS.get(i);
            hit.age += dt;
            if (hit.age >= hit.life) {
                HITS.remove(i);
                continue;
            }
            float t = hit.age / hit.life;
            float e = 1f - (1f - t) * (1f - t) * (1f - t);
            float fade = (1f - t) * Math.min(1f, t * 14f) * op;
            int core = Theme.argb(0xFFFFFF, fade);
            int col = Theme.argb(accent, fade);
            int glow = Theme.argb(accent, fade * bloomK * 0.22f);

            if (hit.style == 3) {
                // хитмаркер у прицела
                float cx = pr.cx, cy = pr.cy;
                float gap = (5f + 9f * e) * u;
                float len = (9f + 4f * (1f - e)) * u * size;
                float th = 2.6f * u;
                for (int k = 0; k < 4; k++) {
                    float sx = (k & 1) == 0 ? -1 : 1, sy = (k & 2) == 0 ? -1 : 1;
                    float x1 = cx + sx * gap, y1 = cy + sy * gap;
                    float x2 = cx + sx * (gap + len), y2 = cy + sy * (gap + len);
                    if (bloom) Draw.line(ctx, x1, y1, x2, y2, th * 4f, glow);
                    Draw.line(ctx, x1, y1, x2, y2, th + 2f * u, col);
                    Draw.line(ctx, x1, y1, x2, y2, th * 0.6f, core);
                }
                continue;
            }

            float[] c = pr.project(hit.x, hit.y, hit.z);
            if (c == null) continue;
            float L = pr.focal * 0.7f * size / c[2];
            if (L > pr.cx * 3f) continue;

            switch (hit.style) {
                case 0 -> {
                    // ударная волна двумя кольцами
                    sprite(ctx, pr, id("impact_18"), hit.x, hit.y, hit.z, (0.15f + 0.7f * e) * size, hit.angle + t * 1.5f, false, accent, fade);
                    float e2 = Math.max(0f, e - 0.2f);
                    sprite(ctx, pr, id("impact_3"), hit.x, hit.y, hit.z, (0.1f + 0.9f * e2) * size, 0f, false, accent, fade * 0.45f);
                }
                case 1 -> {
                    // росчерк
                    float dx = (float) Math.cos(hit.angle), dy = (float) Math.sin(hit.angle);
                    float head = (2f * Math.min(1f, t * 2.2f) - 1f);
                    float tail = Math.max(-1f, head - 0.9f);
                    for (int k = 0; k < 3; k++) {
                        float off = (k - 1) * 0.16f * L;
                        float ox = -dy * off, oy = dx * off;
                        float taper = 1f - Math.abs(k - 1) * 0.35f;
                        float x1 = c[0] + dx * L * tail + ox, y1 = c[1] + dy * L * tail + oy;
                        float x2 = c[0] + dx * L * head + ox, y2 = c[1] + dy * L * head + oy;
                        if (bloom) Draw.line(ctx, x1, y1, x2, y2, (5f * u * taper + 2f) * 3.5f, glow);
                        Draw.line(ctx, x1, y1, x2, y2, 5f * u * taper + 2f, col);
                        Draw.line(ctx, x1, y1, x2, y2, 1.8f * u * taper + 0.8f, core);
                    }
                }
                default -> {
                    // лучи
                    int n = 9;
                    for (int k = 0; k < n; k++) {
                        float a = hit.angle + k * 6.2832f / n;
                        float r0 = L * (0.15f + 0.55f * e);
                        float r1 = L * (0.30f + 0.95f * e);
                        float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
                        float th = (4f * (1f - t) + 1f) * u;
                        if (bloom) Draw.line(ctx, c[0] + dx * r0, c[1] + dy * r0, c[0] + dx * r1, c[1] + dy * r1, th * 4f, glow);
                        Draw.line(ctx, c[0] + dx * r0, c[1] + dy * r0, c[0] + dx * r1, c[1] + dy * r1, th, col);
                    }
                    Draw.blob(ctx, c[0], c[1], L * 0.5f * (1f - t), accent, fade * 0.6f);
                }
            }
        }
    }

    private static void renderMark(DrawContext ctx, Proj pr, float dt, int accent) {
        Module m = ModuleManager.get("targetmark");
        boolean active = markTarget != null && markTarget.isAlive()
                && System.currentTimeMillis() - markHitMs < (long) (m.num("duration") * 1000f);
        markAlpha += ((active ? 1f : 0f) - markAlpha) * Math.min(1f, dt * 9f);
        if (markAlpha < 0.01f) {
            if (!active) markTarget = null;
            return;
        }
        if (markTarget == null) return;
        Vec3d goal = new Vec3d(markTarget.getX(), markTarget.getBodyY(0.5), markTarget.getZ());
        if (markPos == null || markPos.squaredDistanceTo(goal) > 64) markPos = goal;
        double k = Math.min(1.0, dt * 18.0);
        markPos = markPos.add(goal.subtract(markPos).multiply(k));
        markAge += dt;
        float h = Math.max(markTarget.getHeight(), 0.8f);
        float size = h * 0.55f * m.num("size") * (1f + 0.05f * (float) Math.sin(markAge * 3.0));
        int style = m.mode("style");
        float spin = markAge * m.num("speed");
        float alpha = markAlpha * m.num("opacity") / 100f;
        float w = Math.max(markTarget.getWidth(), 0.5f);
        double feet = markPos.y - markTarget.getHeight() * 0.5;
        switch (style) {
            case 3 -> // Circle: кольцо под ногами
                    sprite(ctx, pr, id("target_13"), markPos.x, feet + 0.04, markPos.z, w * 1.1f * m.num("size"), spin, true, accent, alpha);
            case 4 -> { // Orbit: три огонька по орбите на уровне груди
                float r = w * 0.95f * m.num("size");
                for (int i = 0; i < 3; i++) {
                    double a = spin * 1.6 + i * Math.PI * 2 / 3;
                    double yy = markPos.y + Math.sin(markAge * 2.2 + i) * markTarget.getHeight() * 0.25;
                    sprite(ctx, pr, id("dingbats_489"), markPos.x + Math.cos(a) * r, yy, markPos.z + Math.sin(a) * r,
                            0.13f * m.num("size"), (float) a, false, accent, alpha);
                }
            }
            case 5 -> { // Ghost: спираль из огоньков, бегущая вверх-вниз
                float r = w * 0.8f * m.num("size");
                float hh = markTarget.getHeight();
                for (int i = 0; i < 10; i++) {
                    double ph = markAge * 1.4 - i * 0.07;
                    double a = spin * 2.0 - i * 0.35;
                    double yy = feet + (0.5 + 0.5 * Math.sin(ph)) * hh;
                    float fa = alpha * (1f - i / 10f);
                    sprite(ctx, pr, id("dingbats_489"), markPos.x + Math.cos(a) * r, yy, markPos.z + Math.sin(a) * r,
                            0.11f * m.num("size") * (1f - i / 14f), 0f, false, accent, fa);
                }
            }
            default -> {
                String tex = TARGET_TEX[Math.min(style, TARGET_TEX.length - 1)];
                sprite(ctx, pr, id(tex), markPos.x, markPos.y, markPos.z, size, spin, false, accent, alpha);
            }
        }
    }

    // ------------------------------------------------------------------ 3D-линии

    private static boolean bloomOn() {
        return ModuleManager.on("bloom");
    }

    /** Отрезок в мире. th - толщина в пикселях Full HD (масштабируется по высоте кадра). */
    private static void line3(DrawContext ctx, Proj pr, double x1, double y1, double z1, double x2, double y2, double z2,
                              float th, int argb, boolean glow) {
        float[] a = pr.project(x1, y1, z1);
        float[] b = pr.project(x2, y2, z2);
        if (a == null || b == null) return;
        if (glow && bloomOn()) {
            float k = ModuleManager.get("bloom").num("strength") / 100f;
            int ga = (int) (((argb >>> 24) & 255) * 0.22f * k);
            if (ga > 1) Draw.line(ctx, a[0], a[1], b[0], b[1], th * 4.5f, (ga << 24) | (argb & 0xFFFFFF));
        }
        Draw.line(ctx, a[0], a[1], b[0], b[1], th, argb);
    }

    private static boolean thirdPerson() {
        return !MinecraftClient.getInstance().options.getPerspective().isFirstPerson();
    }

    // ------------------------------------------------------------------ Hitbox Customizer

    private static void renderHitboxes(DrawContext ctx, Proj pr, float td, int accent, float fbH) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Module m = ModuleManager.get("hitbox");
        float u = fbH / 1080f;
        float th = m.num("width") * u;
        int col = Theme.argb(accent, m.num("opacity") / 100f);
        boolean corners = m.mode("style") == 1;
        double maxD = m.num("range");
        for (net.minecraft.entity.Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le) || !le.isAlive() || e == mc.player) continue;
            if (e.squaredDistanceTo(mc.player) > maxD * maxD) continue;
            if (m.bool("players") && !(e instanceof net.minecraft.entity.player.PlayerEntity)) continue;
            // legit: только то, что игрок видит сам (как ванильные F3+B, без показа сквозь стены)
            if (!mc.player.canSee(e)) continue;
            Vec3d p = e.getLerpedPos(td);
            double hw = e.getWidth() / 2.0, h = e.getHeight();
            box(ctx, pr, p.x - hw, p.y, p.z - hw, p.x + hw, p.y + h, p.z + hw, th, col, corners);
            if (m.bool("look")) {
                Vec3d eye = new Vec3d(p.x, p.y + e.getStandingEyeHeight(), p.z);
                Vec3d dir = e.getRotationVec(td);
                line3(ctx, pr, eye.x, eye.y, eye.z, eye.x + dir.x * 1.6, eye.y + dir.y * 1.6, eye.z + dir.z * 1.6, th, col, true);
            }
        }
    }

    private static void box(DrawContext ctx, Proj pr, double x0, double y0, double z0, double x1, double y1, double z1,
                            float th, int col, boolean corners) {
        double[] xs = {x0, x1}, ys = {y0, y1}, zs = {z0, z1};
        double fx = corners ? (x1 - x0) * 0.25 : (x1 - x0);
        double fy = corners ? (y1 - y0) * 0.2 : (y1 - y0);
        double fz = corners ? (z1 - z0) * 0.25 : (z1 - z0);
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                for (int k = 0; k < 2; k++) {
                    double x = xs[i], y = ys[j], z = zs[k];
                    double sx = i == 0 ? 1 : -1, sy = j == 0 ? 1 : -1, sz = k == 0 ? 1 : -1;
                    // из каждого угла по трём осям; при полном боксе каждое ребро рисуется только один раз
                    if (corners || i == 0) line3(ctx, pr, x, y, z, x + sx * fx, y, z, th, col, true);
                    if (corners || j == 0) line3(ctx, pr, x, y, z, x, y + sy * fy, z, th, col, true);
                    if (corners || k == 0) line3(ctx, pr, x, y, z, x, y, z + sz * fz, th, col, true);
                }
            }
        }
    }

    // ------------------------------------------------------------------ косметика: China Hat, Nimbus, Trails

    private static float cosmeticTime;
    private static final java.util.ArrayDeque<double[]> TRAIL = new java.util.ArrayDeque<>();

    private static void renderChinaHat(DrawContext ctx, Proj pr, float td, int accent, float fbH) {
        if (!thirdPerson()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Module m = ModuleManager.get("chinahat");
        Vec3d p = mc.player.getLerpedPos(td);
        float sz = m.num("size");
        double baseY = p.y + mc.player.getHeight() + 0.02;
        double apexY = baseY + 0.32 * sz;
        double r = 0.62 * sz;
        float u = fbH / 1080f;
        float op = m.num("opacity") / 100f;
        int n = 48;
        float rot = cosmeticTime * m.num("spin");
        int top = Theme.lerp(accent & 0xFFFFFF, 0xFFFFFF, 0.35f) & 0xFFFFFF;
        for (int i = 0; i < n; i++) {
            double a0 = rot + i * Math.PI * 2 / n, a1 = rot + (i + 1) * Math.PI * 2 / n;
            double x0 = p.x + Math.cos(a0) * r, z0 = p.z + Math.sin(a0) * r;
            double x1 = p.x + Math.cos(a1) * r, z1 = p.z + Math.sin(a1) * r;
            // заливка конуса веером полупрозрачных линий + яркий край
            line3(ctx, pr, p.x, apexY, p.z, x0, baseY, z0, 7f * u, Theme.argb(i % 2 == 0 ? accent : top, 0.10f * op), false);
            line3(ctx, pr, x0, baseY, z0, x1, baseY, z1, 2.2f * u, Theme.argb(accent, 0.9f * op), true);
        }
    }

    private static void renderNimbus(DrawContext ctx, Proj pr, float td, int accent, float fbH) {
        if (!thirdPerson()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Module m = ModuleManager.get("nimbus");
        Vec3d p = mc.player.getLerpedPos(td);
        double y = p.y + mc.player.getHeight() + 0.28 + Math.sin(cosmeticTime * 2.0) * 0.03;
        double r = 0.28 * m.num("size");
        float u = fbH / 1080f;
        int col = Theme.argb(Theme.lerp(accent & 0xFFFFFF, 0xFFFFFF, 0.25f) & 0xFFFFFF, m.num("opacity") / 100f);
        int n = 40;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            line3(ctx, pr, p.x + Math.cos(a0) * r, y, p.z + Math.sin(a0) * r,
                    p.x + Math.cos(a1) * r, y, p.z + Math.sin(a1) * r, 3.2f * u, col, true);
        }
    }

    private static void renderTrail(DrawContext ctx, Proj pr, float dt, float td, int accent, float fbH) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Module m = ModuleManager.get("trails");
        float life = m.num("length");
        Vec3d p = mc.player.getLerpedPos(td);
        double now = cosmeticTime;
        double[] last = TRAIL.peekLast();
        if (last == null || (p.x - last[0]) * (p.x - last[0]) + (p.z - last[2]) * (p.z - last[2]) + (p.y - last[1]) * (p.y - last[1]) > 0.0025) {
            TRAIL.addLast(new double[]{p.x, p.y + 0.05, p.z, now});
            if (m.bool("sparkles") && RNG.nextFloat() < 0.25f && LIST.size() < MAX) {
                Fx f = new Fx();
                f.tex = id("dingbats_489");
                f.x = p.x + (RNG.nextDouble() - 0.5) * 0.4;
                f.y = p.y + 0.1 + RNG.nextDouble() * 0.3;
                f.z = p.z + (RNG.nextDouble() - 0.5) * 0.4;
                f.vy = 0.15;
                f.life = 0.8f;
                f.size0 = 0.07f;
                f.size1 = 0f;
                f.spin = 2f;
                f.alphaMax = 0.9f;
                LIST.add(f);
            }
        }
        while (!TRAIL.isEmpty() && now - TRAIL.peekFirst()[3] > life) TRAIL.pollFirst();
        if (TRAIL.size() > 400) TRAIL.pollFirst();
        float u = fbH / 1080f;
        double[] prev = null;
        for (double[] q : TRAIL) {
            if (prev != null) {
                float t = (float) ((now - q[3]) / life);
                float a = (1f - t) * 0.85f;
                line3(ctx, pr, prev[0], prev[1], prev[2], q[0], q[1], q[2], (2f + 5f * (1f - t)) * u * m.num("width"),
                        Theme.argb(accent, a), true);
            }
            prev = q;
        }
    }

    // ------------------------------------------------------------------ проекция

    private record Proj(Vec3d cam, Vec3d fwd, Vec3d right, Vec3d up, float cx, float cy, float focal, float aspectK) {
        /** Возвращает {sx, sy, depth}; depth <= 0.05 - позади камеры. */
        float[] project(double x, double y, double z) {
            double dx = x - cam.x, dy = y - cam.y, dz = z - cam.z;
            double d = dx * fwd.x + dy * fwd.y + dz * fwd.z;
            if (d < 0.05) return null;
            double sx = dx * right.x + dy * right.y + dz * right.z;
            double sy = dx * up.x + dy * up.y + dz * up.z;
            return new float[]{(float) (cx + focal * aspectK * sx / d), (float) (cy - focal * sy / d), (float) d};
        }
    }

    /**
     * Рисует спрайт-квадрат со стороной 2*size в мире. flat - лежит на земле, иначе смотрит в камеру.
     * Перспектива приближается аффинным преобразованием по трём спроецированным точкам.
     */
    private static void sprite(DrawContext ctx, Proj pr, Identifier tex, double x, double y, double z,
                               float size, float rot, boolean flat, int rgb, float alpha) {
        if (alpha <= 0.004f || size <= 0.001f) return;
        double cr = Math.cos(rot), sr = Math.sin(rot);
        if (flat) {
            flatSprite(ctx, pr, tex, x, y, z, new Vec3d(cr * size, 0, sr * size), new Vec3d(-sr * size, 0, cr * size), rgb, alpha);
            return;
        }
        float[] c = pr.project(x, y, z);
        if (c == null) return;
        Vec3d a, b;
        {
            // правая ось и "вниз" экрана, повёрнутые на rot
            Vec3d r = pr.right.multiply(cr * size).add(pr.up.multiply(sr * size));
            Vec3d d = pr.right.multiply(sr * size).add(pr.up.multiply(-cr * size));
            a = r;
            b = d;
        }
        float[] pa = pr.project(x + a.x, y + a.y, z + a.z);
        float[] pb = pr.project(x + b.x, y + b.y, z + b.z);
        if (pa == null || pb == null) return;
        float ax = pa[0] - c[0], ay = pa[1] - c[1];
        float bx = pb[0] - c[0], by = pb[1] - c[1];
        // экранные размеры: пропуск слишком больших и вне экрана
        float ext = Math.abs(ax) + Math.abs(bx) + Math.abs(ay) + Math.abs(by);
        if (ext > pr.cx * 8f) return;
        if (c[0] < -ext || c[0] > pr.cx * 2 + ext || c[1] < -ext || c[1] > pr.cy * 2 + ext) return;

        // bloom: размытая копия текстуры (контур ужат до 160/256), рисуется аддитивно и крупнее
        if (ModuleManager.on("bloom")) {
            Module bm = ModuleManager.get("bloom");
            float strength = bm.num("strength") / 100f;
            float r = 1.6f * bm.num("radius");
            int glowRgb = Theme.lerp(rgb & 0xFFFFFF, 0xFFFFFF, bm.num("whiteness") / 100f) & 0xFFFFFF;
            int ga = Math.min(255, Math.max(0, (int) (alpha * strength * 255f)));
            if (ga > 1) {
                quad(ctx, bloomId(tex), c, ax * r, ay * r, bx * r, by * r, (ga << 24) | glowRgb, Pipelines.SPRITE_ADD);
            }
        }
        int argb = (Math.min(255, Math.max(0, (int) (alpha * 255f))) << 24) | (rgb & 0xFFFFFF);
        quad(ctx, tex, c, ax, ay, bx, by, argb, Pipelines.SPRITE);
    }

    /**
     * Плоский спрайт на земле (кольца прыжка, Circle у маркера). Раньше он рисовался одним аффинным квадратом,
     * и вблизи камеры (от первого лица, кольцо под ногами) перспектива ломалась и спрайт растягивался на весь экран.
     * Теперь квадрат режется на сетку ячеек, каждая проецируется по своим трём углам, а ячейки за камерой
     * отбрасываются - перспектива правильная на любом расстоянии.
     */
    private static void flatSprite(DrawContext ctx, Proj pr, Identifier tex, double x, double y, double z,
                                   Vec3d a, Vec3d b, int rgb, float alpha) {
        if (ModuleManager.on("bloom")) {
            Module bm = ModuleManager.get("bloom");
            float strength = bm.num("strength") / 100f;
            double r = 1.6 * bm.num("radius");
            int glowRgb = Theme.lerp(rgb & 0xFFFFFF, 0xFFFFFF, bm.num("whiteness") / 100f) & 0xFFFFFF;
            int ga = Math.min(255, Math.max(0, (int) (alpha * strength * 255f)));
            if (ga > 1) grid(ctx, pr, bloomId(tex), x, y, z, a.multiply(r), b.multiply(r), (ga << 24) | glowRgb, Pipelines.SPRITE_ADD);
        }
        int argb = (Math.min(255, Math.max(0, (int) (alpha * 255f))) << 24) | (rgb & 0xFFFFFF);
        grid(ctx, pr, tex, x, y, z, a, b, argb, Pipelines.SPRITE);
    }

    private static final int GRID = 8;

    private static void grid(DrawContext ctx, Proj pr, Identifier tex, double x, double y, double z, Vec3d a, Vec3d b,
                             int argb, com.mojang.blaze3d.pipeline.RenderPipeline pipeline) {
        int cell = 256 / GRID;
        // проекции узлов сетки (GRID+1)^2; null - узел за камерой
        float[][] nodes = new float[(GRID + 1) * (GRID + 1)][];
        for (int j = 0; j <= GRID; j++) {
            double v = -1.0 + 2.0 * j / GRID;
            for (int i = 0; i <= GRID; i++) {
                double u = -1.0 + 2.0 * i / GRID;
                nodes[j * (GRID + 1) + i] = pr.project(x + a.x * u + b.x * v, y + a.y * u + b.y * v, z + a.z * u + b.z * v);
            }
        }
        float limit = Math.max(pr.cx, pr.cy) * 4f;
        float k = 1f / cell;
        for (int j = 0; j < GRID; j++) {
            for (int i = 0; i < GRID; i++) {
                float[] tl = nodes[j * (GRID + 1) + i];
                float[] tr = nodes[j * (GRID + 1) + i + 1];
                float[] bl = nodes[(j + 1) * (GRID + 1) + i];
                float[] br = nodes[(j + 1) * (GRID + 1) + i + 1];
                if (tl == null || tr == null || bl == null || br == null) continue;
                float ax = tr[0] - tl[0], ay = tr[1] - tl[1];
                float bx = bl[0] - tl[0], by = bl[1] - tl[1];
                if (Math.abs(ax) + Math.abs(ay) + Math.abs(bx) + Math.abs(by) > limit) continue;
                float minX = Math.min(Math.min(tl[0], tr[0]), Math.min(bl[0], br[0]));
                float maxX = Math.max(Math.max(tl[0], tr[0]), Math.max(bl[0], br[0]));
                float minY = Math.min(Math.min(tl[1], tr[1]), Math.min(bl[1], br[1]));
                float maxY = Math.max(Math.max(tl[1], tr[1]), Math.max(bl[1], br[1]));
                if (maxX < 0 || maxY < 0 || minX > pr.cx * 2 || minY > pr.cy * 2) continue;
                Matrix3x2f m = new Matrix3x2f(ax * k, ay * k, bx * k, by * k, tl[0], tl[1]);
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().mul(m);
                ctx.drawTexture(pipeline, tex, 0, 0, (float) (i * cell), (float) (j * cell), cell, cell, cell, cell, 256, 256, argb);
                ctx.getMatrices().popMatrix();
            }
        }
    }

    private static final java.util.HashMap<Identifier, Identifier> BLOOM_IDS = new java.util.HashMap<>();

    private static Identifier bloomId(Identifier tex) {
        return BLOOM_IDS.computeIfAbsent(tex, t -> Identifier.of(t.getNamespace(), t.getPath().replace(".png", "_bloom.png")));
    }

    /** Квадрат текстуры 256x256 по центру c с экранными полуосями a и b. */
    private static void quad(DrawContext ctx, Identifier tex, float[] c, float ax, float ay, float bx, float by,
                             int argb, com.mojang.blaze3d.pipeline.RenderPipeline pipeline) {
        float k = 1f / 128f;
        Matrix3x2f m = new Matrix3x2f(ax * k, ay * k, bx * k, by * k, c[0] - ax - bx, c[1] - ay - by);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().mul(m);
        ctx.drawTexture(pipeline, tex, 0, 0, 0f, 0f, 256, 256, 256, 256, 256, 256, argb);
        ctx.getMatrices().popMatrix();
    }
}
