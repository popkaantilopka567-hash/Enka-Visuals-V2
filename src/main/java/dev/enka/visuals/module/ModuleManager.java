package dev.enka.visuals.module;

import dev.enka.visuals.module.Module.Category;
import dev.enka.visuals.ui.Anim;
import dev.enka.visuals.ui.Theme;

import java.util.ArrayList;
import java.util.List;

/** Реестр всех модулей. Добавить новый модуль = добавить одну запись в static-блок. */
public final class ModuleManager {
    private static final List<Module> ALL = new ArrayList<>();

    public static final Setting ACCENT_PRESET;
    public static final Setting MENU_KEY;
    public static final Setting HUD_SCALE;
    public static final Setting MENU_SCALE;
    public static final Setting ANIM_SPEED;
    public static final Setting UI_VOLUME;

    public static final String[] MENU_KEY_NAMES = {"Right Shift", "Insert", "Right Alt", "Right Ctrl", "Home"};

    static {
        // ---------- VISUALS ----------
        reg(new Module("crosshair", "Crosshair", "Custom animated crosshair", Category.VISUALS, true, true)
                .add(Setting.mode("style", "Style", 0, "Cross", "Dot", "Ring", "Cross + Dot"))
                .add(Setting.slider("size", "Size", 2, 14, 1, 5))
                .add(Setting.slider("gap", "Gap", 0, 8, 1, 3))
                .add(Setting.slider("thick", "Thickness", 1, 4, 1, 2))
                .add(Setting.bool("dynamic", "Dynamic gap", true))
                .add(Setting.bool("outline", "Outline", true))
                .add(Setting.mode("color", "Color", 0, "Accent", "White")));

        reg(new Module("hitflash", "Hit Flash", "Soft screen-edge flash when you take damage", Category.VISUALS, true, true)
                .add(Setting.slider("intensity", "Intensity", 10, 100, 5, 55)));

        reg(new Module("lowhp", "Low HP Vignette", "Pulsing edges when your health is low", Category.VISUALS, true, false)
                .add(Setting.slider("hearts", "Threshold (hearts)", 2, 10, 1, 5)));

        reg(new Module("hitparticles", "Hit Particles", "Star, heart or question burst on the target you hit", Category.VISUALS, true, true)
                .add(Setting.mode("type", "Shape", 0, "Star", "Heart", "Question"))
                .add(Setting.slider("amount", "Amount", 2, 30, 1, 8))
                .add(Setting.slider("size", "Size", 0.05f, 0.4f, 0.01f, 0.15f)));

        reg(new Module("jumprings", "Jump Rings", "A circle on the ground when you jump", Category.VISUALS, true, false)
                .add(Setting.mode("type", "Style", 0, "Impact", "Glow", "Dashed", "Segments", "Triangle", "Corners"))
                .add(Setting.slider("size", "Radius", 0.3f, 1.5f, 0.1f, 0.8f))
                .add(Setting.slider("opacity", "Opacity", 20, 100, 5, 85)));

        reg(new Module("ambient", "Ambient Particles", "Calm floating shapes around you", Category.VISUALS, true, false)
                .add(Setting.mode("type", "Shape", 0, "Sparkle", "Snowflake", "Flower", "Leaf", "Star", "Halftone star"))
                .add(Setting.slider("density", "Density", 1, 10, 1, 3))
                .add(Setting.slider("size", "Size", 0.05f, 0.4f, 0.01f, 0.14f)));

        reg(new Module("targetmark", "Target Marker", "Target ESP: spiral, circle, orbit or ghost on the entity you attacked", Category.VISUALS, true, true)
                .add(Setting.mode("style", "Style", 0, dev.enka.visuals.fx.WorldFx.TARGET_STYLES))
                .add(Setting.slider("size", "Size", 0.5f, 2.0f, 0.1f, 1.0f))
                .add(Setting.slider("speed", "Spin speed", 0, 6, 0.5f, 1.5f))
                .add(Setting.slider("opacity", "Opacity", 20, 100, 5, 90))
                .add(Setting.slider("duration", "Duration (s)", 1, 8, 0.5f, 3)));

        reg(new Module("hitanim", "Hit Effects", "Shockwave, slash, rays or hitmarker in the world when you hit", Category.VISUALS, true, true)
                .add(Setting.mode("style", "Style", 0, "Shockwave", "Slash", "Rays", "Hitmarker"))
                .add(Setting.slider("size", "Size", 0.5f, 2.0f, 0.1f, 1.0f))
                .add(Setting.slider("opacity", "Opacity", 20, 100, 5, 90)));

        reg(new Module("handanim", "Hand Animations", "Replaces the first-person swing: 9 styles, speed, X/Y/Z and scale", Category.VISUALS, true, true)
                .add(Setting.mode("style", "Swing", 1, dev.enka.visuals.effects.HandAnim.STYLES))
                .add(Setting.slider("duration", "Duration (ms)", 120, 700, 10, 320))
                .add(Setting.slider("intensity", "Intensity", 0.3f, 2.0f, 0.1f, 1.0f))
                .add(Setting.slider("x", "Offset X", -0.5f, 0.5f, 0.05f, 0f))
                .add(Setting.slider("y", "Offset Y", -0.5f, 0.5f, 0.05f, 0f))
                .add(Setting.slider("z", "Offset Z", -0.5f, 0.5f, 0.05f, 0f))
                .add(Setting.slider("scale", "Item scale", 0.5f, 1.5f, 0.05f, 1.0f)));

        reg(new Module("customfog", "Custom Fog", "Real coloured world fog with depth (only denser, never clearer)", Category.VISUALS, true, false)
                .add(Setting.mode("color", "Color", 0, "Accent", "Mist", "Dusk", "Crimson", "Aurora", "Vanilla"))
                .add(Setting.slider("density", "Density", 5, 100, 5, 45))
                .add(Setting.slider("start", "Start", 0, 90, 5, 25))
                .add(Setting.slider("tint", "Tint", 0, 100, 5, 60))
                .add(Setting.bool("sky", "Fog the sky", false)));

        reg(new Module("bloom", "Particle Bloom", "Soft additive glow on particles, rings and markers", Category.VISUALS, true, true)
                .add(Setting.slider("strength", "Strength", 10, 100, 5, 60))
                .add(Setting.slider("radius", "Radius", 0.6f, 2.0f, 0.1f, 1.0f))
                .add(Setting.slider("whiteness", "Hot core", 0, 100, 5, 25)));

        reg(new Module("aspect", "Aspect Ratio", "Stretched resolution look (4:3, 5:4, 16:10 or custom)", Category.VISUALS, true, false)
                .add(Setting.mode("ratio", "Ratio", 1, "Native", "4:3", "5:4", "16:10", "Custom"))
                .add(Setting.slider("stretch", "Custom stretch", 1.0f, 1.6f, 0.02f, 1.2f)));

        reg(new Module("hitcolor", "Hit Color", "Own colour for the damage flash on entities", Category.VISUALS, true, false)
                .add(Setting.mode("color", "Color", 0, "Accent", "White", "Pink", "Mint", "Lilac"))
                .add(Setting.slider("opacity", "Opacity", 20, 90, 5, 60)));

        reg(new Module("hitbox", "Hitbox Customizer", "Coloured hitboxes of visible entities, full or corners", Category.VISUALS, true, false)
                .add(Setting.mode("style", "Style", 0, "Full", "Corners"))
                .add(Setting.slider("width", "Line width", 1, 5, 0.5f, 2))
                .add(Setting.slider("opacity", "Opacity", 20, 100, 5, 80))
                .add(Setting.slider("range", "Range", 4, 32, 1, 16))
                .add(Setting.bool("players", "Players only", true))
                .add(Setting.bool("look", "Look direction", false)));

        reg(new Module("chinahat", "China Hat", "Glowing cone hat on your character (third person)", Category.VISUALS, true, false)
                .add(Setting.slider("size", "Size", 0.6f, 1.6f, 0.05f, 1.0f))
                .add(Setting.slider("spin", "Spin", 0, 4, 0.25f, 0.5f))
                .add(Setting.slider("opacity", "Opacity", 20, 100, 5, 85)));

        reg(new Module("nimbus", "Nimbus", "Angel halo above your head (third person)", Category.VISUALS, true, false)
                .add(Setting.slider("size", "Size", 0.6f, 1.6f, 0.05f, 1.0f))
                .add(Setting.slider("opacity", "Opacity", 20, 100, 5, 90)));

        reg(new Module("trails", "Trails", "Glowing trail under your feet", Category.VISUALS, true, false)
                .add(Setting.slider("length", "Length (s)", 0.3f, 3.0f, 0.1f, 1.2f))
                .add(Setting.slider("width", "Width", 0.5f, 2.0f, 0.1f, 1.0f))
                .add(Setting.bool("sparkles", "Sparkles", true)));

        reg(new Module("fullbright", "Full Bright", "Brightness above the vanilla slider", Category.VISUALS, true, false)
                .add(Setting.slider("level", "Level", 10, 100, 5, 100)));

        reg(new Module("timechanger", "Time Changer", "Visual time of day, only on your screen", Category.VISUALS, true, false)
                .add(Setting.mode("time", "Time", 2, "Morning", "Noon", "Sunset", "Night", "Dawn", "Custom"))
                .add(Setting.slider("custom", "Custom (×1000 ticks)", 0, 24, 0.5f, 13)));

        reg(new Module("rendertweaks", "Render Tweaks", "Hide fire overlay, hurt shake, totem animation, boss bar", Category.VISUALS, true, false)
                .add(Setting.bool("fire", "Hide fire overlay", true))
                .add(Setting.bool("hurtshake", "No hurt shake", true))
                .add(Setting.bool("totem", "Hide totem animation", false))
                .add(Setting.bool("bossbar", "Hide boss bar", false)));

        reg(new Module("hitsound", "Hit Sound", "Custom sound when you hit a mob or player", Category.VISUALS, true, false)
                .add(Setting.mode("sound", "Sound", 0, "Chime", "Orb", "Click", "Bell"))
                .add(Setting.slider("volume", "Volume", 0.1f, 1.5f, 0.1f, 0.8f))
                .add(Setting.slider("pitch", "Pitch", 0.5f, 2.0f, 0.1f, 1.2f)));

        // ---------- HUD ----------
        reg(new Module("watermark", "Watermark", "Name, ping and FPS in a pill", Category.HUD, true, true)
                .add(Setting.bool("name", "Nickname", true))
                .add(Setting.bool("ping", "Ping", true))
                .add(Setting.bool("fps", "FPS", true)));

        reg(new Module("keystrokes", "Keystrokes", "WASD, space and mouse buttons with CPS", Category.HUD, true, true)
                .add(Setting.bool("mouse", "Mouse buttons", true)));

        reg(new Module("armor", "Armor HUD", "Armor pieces with durability", Category.HUD, true, true)
                .add(Setting.mode("layout", "Layout", 0, "Vertical", "Horizontal"))
                .add(Setting.bool("percent", "Show percent", true)));

        reg(new Module("potions", "Potions", "Active effects with timers", Category.HUD, true, true)
                .add(Setting.bool("timer", "Show timer", true)));

        reg(new Module("coords", "Coordinates", "XYZ and facing direction", Category.HUD, true, true)
                .add(Setting.bool("direction", "Direction", true))
                .add(Setting.mode("decimals", "Decimals", 0, "0", "1")));

        reg(new Module("cooldowns", "Cooldowns", "Item cooldowns (pearl, chorus...) with progress", Category.HUD, true, true));

        reg(new Module("target", "Target HUD", "Health of the entity you are looking at", Category.HUD, true, true));

        reg(new Module("deathmarker", "Death Marker", "Distance to the place where you died", Category.HUD, true, true));

        reg(new Module("combo", "Combo Counter", "Hits in a row without taking damage", Category.HUD, true, false));

        reg(new Module("reach", "Reach Display", "Distance of your last hit", Category.HUD, true, false)
                .add(Setting.slider("decimals", "Decimals", 1, 2, 1, 2)));

        // ---------- UTILITIES ----------
        Module accent = new Module("accent", "Accent Color", "Main color of the interface", Category.UTILITIES, false, true)
                .add(Setting.mode("preset", "Preset", 0, Theme.PRESET_NAMES));
        reg(accent);
        ACCENT_PRESET = accent.get("preset");

        Module key = new Module("menukey", "Menu Key", "Key that opens this menu", Category.UTILITIES, false, true)
                .add(Setting.mode("key", "Key", 0, MENU_KEY_NAMES));
        reg(key);
        MENU_KEY = key.get("key");

        Module scale = new Module("hudscale", "HUD Scale", "Size of all HUD widgets", Category.UTILITIES, false, true)
                .add(Setting.slider("scale", "Scale", 0.7f, 1.6f, 0.05f, 1.0f));
        reg(scale);
        HUD_SCALE = scale.get("scale");

        Module mscale = new Module("menuscale", "Menu Scale", "Size of this menu", Category.UTILITIES, false, true)
                .add(Setting.slider("scale", "Scale", 0.7f, 1.4f, 0.05f, 1.0f));
        reg(mscale);
        MENU_SCALE = mscale.get("scale");

        Module anim = new Module("animations", "Animations", "Smooth transitions in menu and widgets", Category.UTILITIES, true, true)
                .add(Setting.slider("speed", "Speed", 0.5f, 2.0f, 0.1f, 1.0f));
        reg(anim);
        ANIM_SPEED = anim.get("speed");

        Module ui = new Module("uisounds", "UI Sounds", "Soft clicks in the menu", Category.UTILITIES, true, true)
                .add(Setting.slider("volume", "Volume", 0.1f, 1.0f, 0.1f, 0.5f));
        reg(ui);
        UI_VOLUME = ui.get("volume");

        reg(new Module("menuglow", "Menu Glow", "Soft glow and sparkles behind the menu", Category.UTILITIES, true, true));

        reg(new Module("menublur", "Menu Blur", "Blurs the game behind the menu", Category.UTILITIES, true, true));

        reg(new Module("menustyle", "Enka Menus", "Main menu and Minecraft settings in the Enka style", Category.UTILITIES, true, true)
                .add(Setting.bool("title", "Custom main menu", true))
                .add(Setting.bool("widgets", "Buttons & sliders", true))
                .add(Setting.bool("background", "Mesh gradient background", true)));
    }

    private static long lastAnimNs = System.nanoTime();

    private ModuleManager() {
    }

    private static void reg(Module m) {
        ALL.add(m);
    }

    public static List<Module> all() {
        return ALL;
    }

    public static List<Module> of(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : ALL) if (m.category == c) out.add(m);
        return out;
    }

    public static Module get(String id) {
        for (Module m : ALL) if (m.id.equals(id)) return m;
        throw new IllegalArgumentException("No module " + id);
    }

    public static boolean on(String id) {
        return get(id).enabled;
    }

    /** Двигает анимацию включения всех модулей. Можно звать несколько раз за кадр: повторный вызов почти ничего не делает. */
    public static void stepAnims() {
        long n = System.nanoTime();
        float dt = Math.min(Math.max((n - lastAnimNs) / 1_000_000_000f, 0f), 0.05f);
        lastAnimNs = n;
        for (Module m : ALL) {
            m.toggleAnim = Anim.step(m.toggleAnim, (m.enabled || !m.toggleable) ? 1f : 0f, 14f, dt);
        }
    }
}
