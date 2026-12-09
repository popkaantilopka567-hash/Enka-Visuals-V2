package dev.enka.visuals.mixin;

import dev.enka.visuals.ui.EnkaTitleScreen;
import dev.enka.visuals.ui.UiStyle;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Подменяет ванильное главное меню на EnkaTitleScreen. */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow
    public ClientWorld world;

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 0)
    private Screen enka$title(Screen screen) {
        try {
            if (!UiStyle.title()) return screen;
        } catch (Throwable t) {
            return screen; // модули ещё не загружены
        }
        // null без мира ваниль тоже превращает в главное меню
        if (screen instanceof TitleScreen || (screen == null && this.world == null)) return new EnkaTitleScreen();
        return screen;
    }
}
