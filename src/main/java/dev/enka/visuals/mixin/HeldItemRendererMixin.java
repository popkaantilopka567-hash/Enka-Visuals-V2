package dev.enka.visuals.mixin;

import dev.enka.visuals.effects.HandAnim;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Единственный миксин мода: добавляет к матрице руки от первого лица смещение и анимацию замаха.
 * Оба хука выбирают аргумент по типу и ничего не отправляют на сервер; если метод в другой версии
 * называется иначе, миксин просто не применится (require = 0), без вылета.
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    /** Прогресс замаха (4-й float: tickProgress, pitch, swingProgress, equipProgress) - только читаем. */
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 2, argsOnly = true, require = 0)
    private float enka$swing(float swing) {
        HandAnim.swing = swing;
        return swing;
    }

    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, require = 0)
    private MatrixStack enka$matrices(MatrixStack matrices) {
        HandAnim.apply(matrices);
        return matrices;
    }
}
