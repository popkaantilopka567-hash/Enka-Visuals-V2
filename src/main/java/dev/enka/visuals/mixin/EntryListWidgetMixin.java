package dev.enka.visuals.mixin;

import dev.enka.visuals.ui.UiStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Списки (настройки, миры, серверы): тёмная полупрозрачная панель и тонкие разделители. */
@Mixin(EntryListWidget.class)
public abstract class EntryListWidgetMixin {
    @Inject(method = "drawMenuListBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void enka$listBg(DrawContext ctx, CallbackInfo ci) {
        if (!UiStyle.widgets()) return;
        UiStyle.listBackground(ctx, (ClickableWidget) (Object) this);
        ci.cancel();
    }

    @Inject(method = "drawHeaderAndFooterSeparators", at = @At("HEAD"), cancellable = true, require = 0)
    private void enka$separators(DrawContext ctx, CallbackInfo ci) {
        if (!UiStyle.widgets()) return;
        UiStyle.separators(ctx, (ClickableWidget) (Object) this);
        ci.cancel();
    }
}
