package dev.enka.visuals.mixin;

import dev.enka.visuals.fx.HitColor;
import dev.enka.visuals.fx.HitColorTarget;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hit Color: верхние 8 строк текстуры оверлея - цвет вспышки урона; перекрашиваем их. */
@Mixin(OverlayTexture.class)
public abstract class OverlayTextureMixin implements HitColorTarget {
    @Shadow
    @Final
    private NativeImageBackedTexture texture;

    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void enka$init(CallbackInfo ci) {
        HitColor.register(this);
    }

    @Override
    public void enka$recolor(int argb) {
        NativeImage img = texture.getImage();
        if (img == null) return;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) img.setColorArgb(x, y, argb);
        }
        texture.upload();
    }
}
