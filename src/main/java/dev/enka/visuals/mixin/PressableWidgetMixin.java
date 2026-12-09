package dev.enka.visuals.mixin;

import dev.enka.visuals.ui.UiStyle;
import net.minecraft.client.font.DrawnTextConsumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Кнопки ванильных экранов в стиле Enka (фон + подпись своим шрифтом). */
@Mixin(PressableWidget.class)
public abstract class PressableWidgetMixin {
    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true, require = 0)
    private void enka$button(DrawContext ctx, CallbackInfo ci) {
        if (!UiStyle.widgets()) return;
        UiStyle.button(ctx, (ClickableWidget) (Object) this);
        ci.cancel();
    }

    @Inject(method = "drawLabel", at = @At("HEAD"), cancellable = true, require = 0)
    private void enka$label(DrawnTextConsumer drawer, CallbackInfo ci) {
        if (!UiStyle.widgets() || UiStyle.pendingCtx == null) return;
        UiStyle.label(UiStyle.pendingCtx, (ClickableWidget) (Object) this);
        ci.cancel();
    }
}
