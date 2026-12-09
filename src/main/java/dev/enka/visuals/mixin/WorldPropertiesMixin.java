package dev.enka.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.enka.visuals.fx.TimeChanger;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Time Changer: подменяет время суток только для отрисовки на клиенте. */
@Mixin(ClientWorld.Properties.class)
public abstract class WorldPropertiesMixin {
    @ModifyReturnValue(method = "getTimeOfDay", at = @At("RETURN"), require = 0)
    private long enka$time(long t) {
        return TimeChanger.time(t);
    }
}
