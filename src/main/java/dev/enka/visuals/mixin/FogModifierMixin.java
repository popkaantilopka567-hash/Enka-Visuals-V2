package dev.enka.visuals.mixin;

import dev.enka.visuals.fx.CustomFog;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.AtmosphericFogModifier;
import net.minecraft.client.render.fog.FogData;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom Fog: сгущает обычный (воздушный) туман после ванильного расчёта. */
@Mixin(AtmosphericFogModifier.class)
public abstract class FogModifierMixin {
    @Inject(method = "applyStartEndModifier", at = @At("TAIL"), require = 0)
    private void enka$fog(FogData data, Camera camera, ClientWorld world, float viewDistance,
                          RenderTickCounter tickCounter, CallbackInfo ci) {
        CustomFog.apply(data, viewDistance);
    }
}
