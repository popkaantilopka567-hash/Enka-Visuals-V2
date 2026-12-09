package dev.enka.visuals.mixin;

import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Render Tweaks: огонь на экране, когда горишь (сам эффект горения и урон не меняются). */
@Mixin(InGameOverlayRenderer.class)
public abstract class OverlayRendererMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void enka$noFire(CallbackInfo ci) {
        if (ModuleManager.on("rendertweaks") && ModuleManager.get("rendertweaks").bool("fire")) ci.cancel();
    }
}
