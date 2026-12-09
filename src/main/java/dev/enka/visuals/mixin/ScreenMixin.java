package dev.enka.visuals.mixin;

import dev.enka.visuals.ui.MeshGradient;
import dev.enka.visuals.ui.UiStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Вместо панорамы в меню (вне мира) - тот же mesh gradient, что и в главном меню. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void enka$background(DrawContext ctx, float delta, CallbackInfo ci) {
        if (!UiStyle.background()) return;
        Screen self = (Screen) (Object) this;
        ctx.fill(0, 0, self.width, self.height, 0xFF000000);
        MeshGradient.draw(ctx, 0, 0, self.width, self.height);
        ci.cancel();
    }
}
