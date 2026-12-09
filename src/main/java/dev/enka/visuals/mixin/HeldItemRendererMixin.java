package dev.enka.visuals.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.enka.visuals.effects.HandAnim;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hand Animations: полностью заменяет анимацию удара от первого лица.
 * 1) На входе в renderFirstPersonItem ванильный прогресс замаха обнуляется (ванильная анимация выключается),
 *    а сам прогресс запоминается и запускает свою анимацию со своим таймером.
 * 2) Сразу после applyEquipOffset (точка хвата руки) применяется своя анимация, смещение XYZ и масштаб.
 * Чисто визуально: ничего не отправляется на сервер, тайминги ударов не меняются.
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    // renderFirstPersonItem(player, F tickProgress, F pitch, hand, F swingProgress, item, F equipProgress, matrices, queue, light)
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 2, argsOnly = true, require = 0)
    private float enka$swing(float swing, @Local(argsOnly = true) Hand hand, @Local(argsOnly = true) ItemStack item) {
        return HandAnim.onSwing(hand, item, swing);
    }

    @Inject(method = "renderFirstPersonItem",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipOffset(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/Arm;F)V",
                    shift = At.Shift.AFTER),
            require = 0)
    private void enka$afterEquip(CallbackInfo ci, @Local(argsOnly = true) MatrixStack matrices, @Local(argsOnly = true) Hand hand) {
        HandAnim.apply(matrices, hand);
    }
}
