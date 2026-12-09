package dev.enka.visuals.mixin;

import dev.enka.visuals.ui.UiStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Слайдеры ванильных настроек в стиле Enka. */
@Mixin(SliderWidget.class)
public abstract class SliderWidgetMixin {
    @Shadow
    protected double value;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true, require = 0)
    private void enka$slider(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!UiStyle.widgets()) return;
        UiStyle.slider(ctx, (ClickableWidget) (Object) this, value);
        ci.cancel();
    }
}
