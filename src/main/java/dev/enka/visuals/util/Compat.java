package dev.enka.visuals.util;

import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.Camera;

/**
 * Все вызовы Minecraft API, которые чаще всего меняются между версиями, собраны здесь.
 * Если при смене версии что-то не компилируется - правится только этот файл (и Draw.java).
 */
public final class Compat {
    private static final SoundEvent UI_CLICK = SoundEvent.of(Identifier.of("enkavisuals", "ui_click"));

    private Compat() {
    }

    private static java.lang.reflect.Field camPosField;

    /**
     * Позиция камеры. Геттер у Camera в 1.21.11 переименовывался, поэтому берём единственное поле типа Vec3d
     * через reflection (работает и в dev, и в продакшене); запасной вариант - глаза игрока.
     */
    public static Vec3d cameraPos(Camera cam) {
        try {
            if (camPosField == null) {
                for (java.lang.reflect.Field f : Camera.class.getDeclaredFields()) {
                    if (f.getType() == Vec3d.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        camPosField = f;
                        break;
                    }
                }
            }
            if (camPosField != null) {
                Object v = camPosField.get(cam);
                if (v instanceof Vec3d p) return p;
            }
        } catch (Throwable ignored) {
        }
        var pl = MinecraftClient.getInstance().player;
        return pl != null ? pl.getEyePos() : Vec3d.ZERO;
    }

    /** Доля тика для плавной интерполяции позиций. */
    public static float tickDelta() {
        try {
            return MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(true);
        } catch (Throwable t) {
            return 1f;
        }
    }

    public static void sound(SoundEvent s, float volume, float pitch) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(s, pitch, volume));
    }

    /** Тихий клик интерфейса. */
    public static void uiClick(float pitch) {
        if (!ModuleManager.on("uisounds")) return;
        // звук typewriter из ресурсов мода; событие не регистрируется в реестре (мод чисто клиентский)
        float p = 0.9f + (pitch - 0.8f) * 0.35f;
        sound(UI_CLICK, ModuleManager.UI_VOLUME.v * 0.8f, p);
    }

    public static SoundEvent hitSound(int mode) {
        switch (mode) {
            case 1:
                return SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 2:
                return SoundEvents.BLOCK_COMPARATOR_CLICK;
            case 3:
                return SoundEvents.BLOCK_BELL_USE;
            default:
                return SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
        }
    }
}
