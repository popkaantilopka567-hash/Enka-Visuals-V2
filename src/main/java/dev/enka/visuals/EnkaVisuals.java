package dev.enka.visuals;

import dev.enka.visuals.effects.Effects;
import dev.enka.visuals.hud.HudRenderer;
import dev.enka.visuals.util.Config;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

/** Точка входа Enka Visuals (клиентский мод Fabric для Minecraft 1.21.11). */
public final class EnkaVisuals implements ClientModInitializer {
    public static final String ID = "enkavisuals";

    @Override
    public void onInitializeClient() {
        HudRenderer.init();
        Config.load();
        Effects.init();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.save());
    }
}
