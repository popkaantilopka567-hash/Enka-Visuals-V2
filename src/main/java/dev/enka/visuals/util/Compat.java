package dev.enka.visuals.util;

import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * Все вызовы Minecraft API, которые чаще всего меняются между версиями, собраны здесь.
 * Если при смене версии что-то не компилируется - правится только этот файл (и Draw.java).
 */
public final class Compat {
    private Compat() {
    }

    public static void particle(ParticleEffect type, double x, double y, double z, double vx, double vy, double vz) {
        ClientWorld w = MinecraftClient.getInstance().world;
        if (w != null) w.addParticleClient(type, x, y, z, vx, vy, vz);
    }

    public static void sound(SoundEvent s, float volume, float pitch) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(s, pitch, volume));
    }

    /** Тихий клик интерфейса. */
    public static void uiClick(float pitch) {
        if (!ModuleManager.on("uisounds")) return;
        sound(SoundEvents.BLOCK_COMPARATOR_CLICK, ModuleManager.UI_VOLUME.v * 0.6f, pitch);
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
