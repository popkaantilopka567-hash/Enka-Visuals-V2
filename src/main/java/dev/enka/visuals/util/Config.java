package dev.enka.visuals.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.enka.visuals.hud.HudRenderer;
import dev.enka.visuals.hud.Widget;
import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import dev.enka.visuals.module.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Сохранение настроек в config/enkavisuals.json. Любая ошибка чтения игнорируется - остаются значения по умолчанию. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Config() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("enkavisuals.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            JsonObject root = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), JsonObject.class);
            if (root == null) return;

            JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : ModuleManager.all()) {
                if (!mods.has(m.id)) continue;
                JsonObject o = mods.getAsJsonObject(m.id);
                if (m.toggleable && o.has("enabled")) {
                    m.enabled = o.get("enabled").getAsBoolean();
                    m.toggleAnim = m.enabled ? 1f : 0f;
                }
                if (!o.has("settings")) continue;
                JsonObject so = o.getAsJsonObject("settings");
                for (Setting s : m.settings) {
                    if (!so.has(s.id)) continue;
                    JsonElement e = so.get(s.id);
                    try {
                        switch (s.type) {
                            case BOOL:
                                s.b = e.getAsBoolean();
                                s.anim = s.b ? 1f : 0f;
                                break;
                            case SLIDER:
                                s.v = Math.max(s.min, Math.min(s.max, e.getAsFloat()));
                                s.anim = s.normalized();
                                break;
                            default:
                                s.mode = Math.max(0, Math.min(s.modes.length - 1, e.getAsInt()));
                        }
                    } catch (RuntimeException ignored) {
                        // испорченное значение - оставляем по умолчанию
                    }
                }
            }

            JsonObject hud = root.has("hud") ? root.getAsJsonObject("hud") : new JsonObject();
            for (Widget w : HudRenderer.widgets()) {
                if (!hud.has(w.module.id)) continue;
                var a = hud.getAsJsonArray(w.module.id);
                if (a.size() == 2) {
                    w.fx = Math.max(0f, Math.min(1f, a.get(0).getAsFloat()));
                    w.fy = Math.max(0f, Math.min(1f, a.get(1).getAsFloat()));
                }
            }
        } catch (Exception ignored) {
            // нет доступа или битый файл - работаем с настройками по умолчанию
        }
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            JsonObject mods = new JsonObject();
            for (Module m : ModuleManager.all()) {
                JsonObject o = new JsonObject();
                if (m.toggleable) o.addProperty("enabled", m.enabled);
                JsonObject so = new JsonObject();
                for (Setting s : m.settings) {
                    switch (s.type) {
                        case BOOL:
                            so.addProperty(s.id, s.b);
                            break;
                        case SLIDER:
                            so.addProperty(s.id, s.v);
                            break;
                        default:
                            so.addProperty(s.id, s.mode);
                    }
                }
                o.add("settings", so);
                mods.add(m.id, o);
            }
            root.add("modules", mods);

            JsonObject hud = new JsonObject();
            for (Widget w : HudRenderer.widgets()) {
                var a = new com.google.gson.JsonArray();
                a.add(w.fx);
                a.add(w.fy);
                hud.add(w.module.id, a);
            }
            root.add("hud", hud);

            Path f = file();
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // не критично: настройки просто не сохранятся
        }
    }
}
