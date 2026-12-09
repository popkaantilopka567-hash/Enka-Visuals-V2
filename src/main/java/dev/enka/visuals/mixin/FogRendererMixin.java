package dev.enka.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.enka.visuals.fx.CustomFog;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Custom Fog: подкрашивает цвет тумана (и горизонта) выбранным цветом. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @ModifyReturnValue(method = "getFogColor", at = @At("RETURN"), require = 0)
    private Vector4f enka$fogColor(Vector4f color) {
        return CustomFog.color(color);
    }
}
