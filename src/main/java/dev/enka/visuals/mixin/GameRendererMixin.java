package dev.enka.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.enka.visuals.fx.AspectRatio;
import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aspect Ratio и часть Render Tweaks (тряска камеры от урона, анимация тотема). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @ModifyReturnValue(method = "getBasicProjectionMatrix", at = @At("RETURN"), require = 0)
    private Matrix4f enka$aspect(Matrix4f m) {
        float f = AspectRatio.factor();
        if (f != 1f && m != null) m.m00(m.m00() * f);
        return m;
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void enka$noHurtShake(CallbackInfo ci) {
        if (ModuleManager.on("rendertweaks") && ModuleManager.get("rendertweaks").bool("hurtshake")) ci.cancel();
    }

    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void enka$noTotem(CallbackInfo ci) {
        if (ModuleManager.on("rendertweaks") && ModuleManager.get("rendertweaks").bool("totem")) ci.cancel();
    }
}
