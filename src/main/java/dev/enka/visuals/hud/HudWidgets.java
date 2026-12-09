package dev.enka.visuals.hud;

import dev.enka.visuals.effects.Effects;
import dev.enka.visuals.ui.Anim;
import dev.enka.visuals.ui.Draw;
import dev.enka.visuals.ui.Fonts;
import dev.enka.visuals.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Все HUD-виджеты Enka Visuals. */
public final class HudWidgets {
    private HudWidgets() {
    }

    public static List<Widget> create() {
        List<Widget> l = new ArrayList<>();
        l.add(new Watermark());
        l.add(new Keystrokes());
        l.add(new Armor());
        l.add(new Potions());
        l.add(new Coords());
        l.add(new Target());
        l.add(new DeathMarker());
        l.add(new Combo());
        l.add(new Reach());
        l.add(new Cooldowns());
        return l;
    }

    // ================================================================== Watermark

    static final class Watermark extends Widget {
        Watermark() {
            super("watermark", "Watermark", 1.0f, 0.0f);
        }

        private static final float PAD = 14f, GAP = 12f, SIZE = 14f;
        private String name = "";
        private String ping = "";
        private String fps = "";

        @Override
        protected void measure(boolean editing) {
            MinecraftClient mc = mc();
            name = mc.getSession().getUsername();
            fps = mc.getCurrentFps() + " FPS";
            ping = latency(mc) + " ms";
            float cw = PAD + 16f + 10f + Fonts.width("Enka", SIZE);
            if (module.bool("name")) cw += GAP * 2 + 1 + 22 + 8 + Fonts.width(name, SIZE);
            if (module.bool("ping")) cw += GAP * 2 + 1 + Fonts.width(ping, SIZE);
            if (module.bool("fps")) cw += GAP * 2 + 1 + Fonts.width(fps, SIZE);
            w = cw + PAD;
            h = 34f;
        }

        private static int latency(MinecraftClient mc) {
            ClientPlayNetworkHandler h = mc.getNetworkHandler();
            if (h == null || mc.player == null) return 0;
            PlayerListEntry e = h.getPlayerListEntry(mc.player.getName().getString());
            return e == null ? 0 : e.getLatency();
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            panel(c, 0, 0, w, h, h / 2f);
            float x = PAD;
            Draw.badge(c, x, (h - 16f) / 2f, 16f, accent());
            x += 16f + 10f;
            Fonts.draw(c, "Enka", x, midY(h, SIZE), SIZE, fg());
            x += Fonts.width("Enka", SIZE);
            if (module.bool("name")) {
                x = sep(c, x);
                Draw.head(c, x, (h - 22f) / 2f, 22f, name);
                x += 22f + 8f;
                Fonts.draw(c, name, x, midY(h, SIZE), SIZE, fg());
                x += Fonts.width(name, SIZE);
            }
            if (module.bool("ping")) {
                x = sep(c, x);
                Fonts.draw(c, ping, x, midY(h, SIZE), SIZE, fg());
                x += Fonts.width(ping, SIZE);
            }
            if (module.bool("fps")) {
                x = sep(c, x);
                Fonts.draw(c, fps, x, midY(h, SIZE), SIZE, fg());
            }
        }

        private float sep(DrawContext c, float x) {
            x += GAP;
            Draw.rect(c, x, h / 2f - 7f, 1f, 14f, Theme.argb(Theme.FG, 0.16f));
            return x + 1f + GAP;
        }
    }

    // ================================================================== Keystrokes

    static final class Keystrokes extends Widget {
        private static final float CELL = 38f, GAP = 6f;
        private final float[] a = new float[7];
        private final boolean[] down = new boolean[7];

        Keystrokes() {
            super("keystrokes", "Keystrokes", 0.0f, 0.50f);
        }

        @Override
        protected void update(float dt, boolean editing) {
            MinecraftClient mc = mc();
            var o = mc.options;
            boolean live = !editing && mc.currentScreen == null;
            down[0] = live && o.forwardKey.isPressed();
            down[1] = live && o.leftKey.isPressed();
            down[2] = live && o.backKey.isPressed();
            down[3] = live && o.rightKey.isPressed();
            down[4] = live && o.jumpKey.isPressed();
            down[5] = live && o.attackKey.isPressed();
            down[6] = live && o.useKey.isPressed();
            for (int i = 0; i < a.length; i++) a[i] = Anim.step(a[i], down[i] ? 1f : 0f, 22f, dt);
        }

        @Override
        protected void measure(boolean editing) {
            w = CELL * 3 + GAP * 2;
            h = CELL * 2 + GAP + GAP + 26f + (module.bool("mouse") ? GAP + CELL : 0f);
        }

        private void key(DrawContext c, float x, float y, float kw, float kh, int idx, String label, String sub) {
            float t = a[idx];
            int base = Theme.argb(Theme.BG, 0.80f);
            int on = Theme.opaque(Theme.accent());
            Draw.rrect(c, x, y, kw, kh, 9f, Theme.lerp(base, on, t));
            Draw.rrectOutline(c, x, y, kw, kh, 9f, Theme.argb(Theme.FG, 0.09f * (1f - t)));
            int tc = Theme.lerp(fg(), Theme.opaque(Theme.BG), t);
            if (sub == null) {
                Fonts.drawCentered(c, label, x + kw / 2f, y + midY(kh, 14f), 14f, tc);
            } else {
                Fonts.drawCentered(c, label, x + kw / 2f, y + kh / 2f - 12f, 13f, tc);
                Fonts.drawCentered(c, sub, x + kw / 2f, y + kh / 2f + 3f, 11f, Theme.lerp(muted(), Theme.opaque(Theme.BG), t));
            }
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            key(c, CELL + GAP, 0, CELL, CELL, 0, "W", null);
            key(c, 0, CELL + GAP, CELL, CELL, 1, "A", null);
            key(c, CELL + GAP, CELL + GAP, CELL, CELL, 2, "S", null);
            key(c, (CELL + GAP) * 2, CELL + GAP, CELL, CELL, 3, "D", null);
            float y = CELL * 2 + GAP * 2;
            key(c, 0, y, w, 26f, 4, "Space", null);
            if (module.bool("mouse")) {
                float mw = (w - GAP) / 2f;
                y += 26f + GAP;
                key(c, 0, y, mw, CELL, 5, "LMB", Effects.cps(false) + " CPS");
                key(c, mw + GAP, y, mw, CELL, 6, "RMB", Effects.cps(true) + " CPS");
            }
        }
    }

    // ================================================================== Armor

    static final class Armor extends Widget {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        private final List<ItemStack> stacks = new ArrayList<>();
        private ItemStack[] sample;

        Armor() {
            super("armor", "Armor HUD", 0.0f, 0.90f);
        }

        @Override
        protected void update(float dt, boolean editing) {
            stacks.clear();
            ClientPlayerEntity p = mc().player;
            if (p != null) {
                for (EquipmentSlot s : SLOTS) {
                    ItemStack st = p.getEquippedStack(s);
                    if (!st.isEmpty()) stacks.add(st);
                }
            }
            if (stacks.isEmpty() && editing) {
                if (sample == null) {
                    sample = new ItemStack[]{new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                            new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)};
                }
                for (ItemStack s : sample) stacks.add(s);
            }
        }

        @Override
        protected boolean active(boolean editing) {
            return !stacks.isEmpty();
        }

        private boolean vertical() {
            return module.mode("layout") == 0;
        }

        @Override
        protected void measure(boolean editing) {
            int n = Math.max(1, stacks.size());
            if (vertical()) {
                w = module.bool("percent") ? 112f : 96f;
                h = 16f + n * 28f;
            } else {
                w = 16f + n * 44f;
                h = module.bool("percent") ? 62f : 46f;
            }
        }

        private static float frac(ItemStack s) {
            if (!s.isDamageable()) return 1f;
            return Math.max(0f, 1f - s.getDamage() / (float) Math.max(1, s.getMaxDamage()));
        }

        private static int durColor(float f) {
            if (f < 0.25f) return Theme.opaque(Theme.DANGER);
            return Theme.lerp(Theme.opaque(Theme.accent()), fgs(), Math.max(0f, (f - 0.5f) * 2f));
        }

        private static int fgs() {
            return Theme.opaque(Theme.FG);
        }

        private void item(DrawContext c, ItemStack s, float x, float y) {
            c.getMatrices().pushMatrix();
            c.getMatrices().translate(x, y);
            c.getMatrices().scale(1.25f, 1.25f);
            c.drawItem(s, 0, 0);
            c.getMatrices().popMatrix();
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            panel(c, 0, 0, w, h, 12f);
            boolean pct = module.bool("percent");
            for (int i = 0; i < stacks.size(); i++) {
                ItemStack s = stacks.get(i);
                float f = frac(s);
                if (vertical()) {
                    float y = 8f + i * 28f;
                    item(c, s, 10f, y + 2f);
                    float bx = 38f, bw = pct ? 36f : w - 38f - 12f;
                    Draw.rrect(c, bx, y + 12f, bw, 4f, 2f, Theme.argb(Theme.FG, 0.12f));
                    Draw.rrect(c, bx, y + 12f, Math.max(2f, bw * f), 4f, 2f, durColor(f));
                    if (pct) Fonts.drawRight(c, Math.round(f * 100f) + "%", w - 12f, y + 8f, 12f, fg());
                } else {
                    float x = 8f + i * 44f;
                    item(c, s, x + 8f, 8f);
                    if (pct) {
                        Fonts.drawCentered(c, Math.round(f * 100f) + "%", x + 18f, 38f, 11f, durColor(f));
                    } else {
                        Draw.rrect(c, x + 4f, 36f, 28f, 4f, 2f, Theme.argb(Theme.FG, 0.12f));
                        Draw.rrect(c, x + 4f, 36f, Math.max(2f, 28f * f), 4f, 2f, durColor(f));
                    }
                }
            }
        }
    }

    // ================================================================== Potions

    static final class Potions extends Widget {
        private static final class Row {
            String name;
            String time;
            int color;
            boolean urgent;
            float sort;
        }

        private final List<Row> rows = new ArrayList<>();

        Potions() {
            super("potions", "Potions", 1.0f, 0.45f);
        }

        private static String roman(int n) {
            String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
            return n >= 1 && n < r.length ? r[n] : String.valueOf(n);
        }

        private static String time(int ticks) {
            int s = Math.max(0, ticks / 20);
            return (s / 60) + ":" + String.format(Locale.ROOT, "%02d", s % 60);
        }

        @Override
        protected void update(float dt, boolean editing) {
            rows.clear();
            ClientPlayerEntity p = mc().player;
            if (p != null) {
                for (StatusEffectInstance e : p.getStatusEffects()) {
                    Row r = new Row();
                    var type = e.getEffectType().value();
                    r.name = type.getName().getString() + (e.getAmplifier() > 0 ? " " + roman(e.getAmplifier() + 1) : "");
                    r.time = e.isInfinite() ? "inf" : time(e.getDuration());
                    r.color = Theme.opaque(type.getColor());
                    r.urgent = !e.isInfinite() && e.getDuration() < 200;
                    r.sort = e.isInfinite() ? Float.MAX_VALUE : e.getDuration();
                    rows.add(r);
                }
                rows.sort(Comparator.comparingDouble((Row r) -> r.sort).reversed());
            }
            if (rows.isEmpty() && editing) {
                Row a = new Row();
                a.name = "Speed II";
                a.time = "1:20";
                a.color = 0xFF7CAFC6;
                Row b = new Row();
                b.name = "Strength I";
                b.time = "0:45";
                b.color = 0xFF932423;
                rows.add(a);
                rows.add(b);
            }
        }

        @Override
        protected boolean active(boolean editing) {
            return !rows.isEmpty();
        }

        @Override
        protected void measure(boolean editing) {
            float mw = Fonts.width("Potions", 13f) + 40f;
            for (Row r : rows) {
                float rw = 14f + Fonts.width(r.name, 13f) + 20f + (module.bool("timer") ? Fonts.width(r.time, 12f) : 0f) + 14f;
                mw = Math.max(mw, rw);
            }
            w = Math.max(150f, mw);
            h = 36f + rows.size() * 26f + 4f;
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            panel(c, 0, 0, w, h, 12f);
            Draw.rect(c, 14f, 29f, w - 28f, 1f, Theme.argb(Theme.FG, 0.08f));
            Draw.circle(c, 21f, 15f, 3f, accent());
            Fonts.draw(c, "Potions", 32f, 15f - Fonts.cap(13f) / 2f, 13f, fg());
            float t = System.currentTimeMillis() / 1000f;
            for (int i = 0; i < rows.size(); i++) {
                Row r = rows.get(i);
                float y = 36f + i * 26f;
                Draw.rrect(c, 14f, y + 5f, 3f, 14f, 1.5f, r.color);
                Fonts.draw(c, r.name, 25f, y + 12f - Fonts.cap(13f) / 2f, 13f, fg());
                if (module.bool("timer")) {
                    float pulse = r.urgent ? 0.55f + 0.45f * (float) Math.sin(t * 7f) : 1f;
                    Fonts.drawRight(c, r.time, w - 14f, y + 12f - Fonts.cap(12f) / 2f, 12f, Draw.withAlpha(r.urgent ? Theme.opaque(Theme.DANGER) : muted(), pulse));
                }
            }
        }
    }

    // ================================================================== Coordinates

    static final class Coords extends Widget {
        private String[] vals = {"0", "0", "0"};
        private String dir = "N";

        Coords() {
            super("coords", "Coordinates", 0.0f, 0.0f);
        }

        private static final String[] DIRS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

        @Override
        protected void update(float dt, boolean editing) {
            ClientPlayerEntity p = mc().player;
            if (p == null) return;
            boolean dec = module.mode("decimals") == 1;
            double[] v = {p.getX(), p.getY(), p.getZ()};
            for (int i = 0; i < 3; i++) {
                vals[i] = dec ? String.format(Locale.ROOT, "%.1f", v[i]) : String.valueOf((int) Math.floor(v[i]));
            }
            float yaw = ((p.getYaw() % 360f) + 360f) % 360f;
            dir = DIRS[Math.round(yaw / 45f) % 8];
        }

        @Override
        protected void measure(boolean editing) {
            float cw = 14f;
            String[] lab = {"X", "Y", "Z"};
            for (int i = 0; i < 3; i++) cw += Fonts.width(lab[i], 11f) + 6f + Fonts.width(vals[i], 13f) + 14f;
            if (module.bool("direction")) cw += 1f + 14f + Fonts.width(dir, 13f);
            w = cw + 4f;
            h = 30f;
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            panel(c, 0, 0, w, h, 11f);
            float x = 14f;
            String[] lab = {"X", "Y", "Z"};
            for (int i = 0; i < 3; i++) {
                Fonts.draw(c, lab[i], x, midY(h, 11f), 11f, muted());
                x += Fonts.width(lab[i], 11f) + 6f;
                Fonts.draw(c, vals[i], x, midY(h, 13f), 13f, fg());
                x += Fonts.width(vals[i], 13f) + 14f;
            }
            if (module.bool("direction")) {
                Draw.rect(c, x - 7f, h / 2f - 7f, 1f, 14f, Theme.argb(Theme.FG, 0.16f));
                Fonts.draw(c, dir, x + 7f, midY(h, 13f), 13f, accent());
            }
        }
    }

    // ================================================================== Target HUD

    static final class Target extends Widget {
        private String name = "Player";
        private float hp = 20f, max = 20f, abs = 0f, shown = 20f;
        private long until;
        private boolean player;

        Target() {
            super("target", "Target HUD", 0.5f, 0.60f);
        }

        @Override
        protected void update(float dt, boolean editing) {
            var t = mc().targetedEntity;
            long now = System.currentTimeMillis();
            if (t instanceof LivingEntity le && le.isAlive()) {
                name = le.getName().getString();
                hp = le.getHealth();
                max = Math.max(1f, le.getMaxHealth());
                abs = le.getAbsorptionAmount();
                player = le instanceof net.minecraft.entity.player.PlayerEntity;
                until = now + 1600L;
            }
            if (editing && now > until) {
                name = "Player";
                hp = 19f;
                max = 20f;
                abs = 0f;
                player = false;
            }
            shown = Anim.step(shown, hp, 10f, dt);
        }

        @Override
        protected boolean active(boolean editing) {
            return editing || System.currentTimeMillis() < until;
        }

        @Override
        protected void measure(boolean editing) {
            w = 214f;
            h = 60f;
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            panel(c, 0, 0, w, h, 13f);
            Draw.head(c, 13f, 13f, 34f, player || editing ? name : null);
            float x = 58f;
            Fonts.draw(c, fit(name, 14f, w - x - 14f), x, 14f, 14f, fg());
            float bw = w - x - 66f;
            float f = Math.max(0f, Math.min(1f, shown / max));
            Draw.rrect(c, x, 38f, bw, 6f, 3f, Theme.argb(Theme.FG, 0.12f));
            int col = Theme.lerp(Theme.opaque(Theme.DANGER), accent(), Math.min(1f, f * 1.6f));
            Draw.rrect(c, x, 38f, Math.max(3f, bw * f), 6f, 3f, col);
            String t = Math.round(hp + abs) + " hp";
            Fonts.drawRight(c, t, w - 14f, 41f - Fonts.cap(12f) / 2f, 12f, fg());
        }
    }

    // ================================================================== Death marker

    static final class DeathMarker extends Widget {
        private float dist;
        private boolean has;

        DeathMarker() {
            super("deathmarker", "Death Marker", 0.5f, 0.0f);
        }

        @Override
        protected void update(float dt, boolean editing) {
            has = false;
            ClientPlayerEntity p = mc().player;
            if (p == null || mc().world == null) return;
            Optional<GlobalPos> d = p.getLastDeathPos();
            if (d.isPresent() && d.get().dimension().equals(mc().world.getRegistryKey())) {
                BlockPos b = d.get().pos();
                dist = (float) Math.sqrt(p.squaredDistanceTo(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5));
                has = true;
            } else if (editing) {
                dist = 13f;
                has = true;
            }
        }

        @Override
        protected boolean active(boolean editing) {
            return has;
        }

        @Override
        protected void measure(boolean editing) {
            String d = Math.round(dist) + " m";
            w = 14f + 18f + Fonts.width("Death marker", 13f) + 12f + Fonts.width(d, 12f) + 14f;
            h = 44f;
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            float ph = 30f;
            panel(c, 0, 0, w, ph, 11f);
            // череп: квадрат с глазами
            float sx = 14f, sy = ph / 2f - 5f;
            Draw.rrect(c, sx, sy, 10f, 10f, 3f, accent());
            Draw.rect(c, sx + 2f, sy + 3.5f, 2f, 2f, Theme.opaque(Theme.BG));
            Draw.rect(c, sx + 6f, sy + 3.5f, 2f, 2f, Theme.opaque(Theme.BG));
            Fonts.draw(c, "Death marker", 32f, midY(ph, 13f), 13f, fg());
            String d = Math.round(dist) + " m";
            Fonts.drawRight(c, d, w - 14f, midY(ph, 12f), 12f, accent());
            Draw.circle(c, w / 2f, ph + 9f, 3f, accent());
            Draw.circle(c, w / 2f, ph + 9f, 5f, Theme.argb(Theme.accent(), 0.25f));
        }
    }

    // ================================================================== Combo

    static final class Combo extends Widget {
        Combo() {
            super("combo", "Combo Counter", 0.60f, 0.46f);
        }

        @Override
        protected boolean active(boolean editing) {
            return editing || Effects.combo > 0;
        }

        @Override
        protected void measure(boolean editing) {
            w = 86f;
            h = 46f;
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            int n = Effects.combo > 0 ? Effects.combo : 3;
            panel(c, 0, 0, w, h, 12f);
            String s = "x" + n;
            Fonts.drawCentered(c, s, w / 2f, 9f, 20f, accent());
            Fonts.drawCentered(c, "COMBO", w / 2f, 32f, 10f, muted());
        }
    }

    // ================================================================== Reach

    static final class Reach extends Widget {
        Reach() {
            super("reach", "Reach Display", 0.60f, 0.54f);
        }

        @Override
        protected boolean active(boolean editing) {
            return editing || System.currentTimeMillis() - Effects.lastReachMs < 3000L;
        }

        @Override
        protected void measure(boolean editing) {
            w = 112f;
            h = 30f;
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            float r = Effects.lastReach > 0f ? Effects.lastReach : 2.97f;
            String v = String.format(Locale.ROOT, module.num("decimals") >= 2 ? "%.2f" : "%.1f", r);
            panel(c, 0, 0, w, h, 11f);
            Fonts.draw(c, v, 14f, midY(h, 14f), 14f, fg());
            Fonts.drawRight(c, "blocks", w - 14f, midY(h, 11f), 11f, muted());
        }
    }

    // ================================================================== Cooldowns

    static final class Cooldowns extends Widget {
        private final List<ItemStack> stacks = new ArrayList<>();
        private final List<Float> progress = new ArrayList<>();

        Cooldowns() {
            super("cooldowns", "Cooldowns", 0.0f, 0.75f);
        }

        @Override
        protected boolean active(boolean editing) {
            return editing || !stacks.isEmpty();
        }

        @Override
        protected void update(float dt, boolean editing) {
            stacks.clear();
            progress.clear();
            ClientPlayerEntity p = mc().player;
            if (p == null) return;
            if (editing) {
                stacks.add(new ItemStack(Items.ENDER_PEARL));
                progress.add(0.6f);
                stacks.add(new ItemStack(Items.CHORUS_FRUIT));
                progress.add(0.25f);
                return;
            }
            var cd = p.getItemCooldownManager();
            float td = dev.enka.visuals.util.Compat.tickDelta();
            List<net.minecraft.item.Item> seen = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                ItemStack s = i < 9 ? p.getInventory().getStack(i) : p.getOffHandStack();
                if (s.isEmpty() || seen.contains(s.getItem())) continue;
                if (cd.isCoolingDown(s)) {
                    seen.add(s.getItem());
                    stacks.add(s);
                    progress.add(cd.getCooldownProgress(s, td));
                }
            }
        }

        @Override
        protected void measure(boolean editing) {
            w = 150f;
            h = 12f + Math.max(1, stacks.size()) * 28f;
        }

        @Override
        protected void draw(DrawContext c, boolean editing) {
            panel(c, 0, 0, w, h, 12f);
            for (int i = 0; i < stacks.size(); i++) {
                float y = 6f + i * 28f;
                c.getMatrices().pushMatrix();
                c.getMatrices().translate(10f, y + 4f);
                c.getMatrices().scale(1.25f, 1.25f);
                c.drawItem(stacks.get(i), 0, 0);
                c.getMatrices().popMatrix();
                float f = 1f - progress.get(i);
                float bx = 40f, bw = w - 40f - 12f;
                Draw.rrect(c, bx, y + 12f, bw, 5f, 2.5f, Theme.argb(Theme.FG, 0.12f));
                Draw.rrect(c, bx, y + 12f, Math.max(5f, bw * f), 5f, 2.5f, Theme.opaque(Theme.accent()));
            }
        }
    }
}
