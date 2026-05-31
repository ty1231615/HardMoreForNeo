package org.plugin.hardmore.mixins;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffect.class)
public abstract class MobEffectMixin {

    /**
     * 毒による定期ダメージを完全に無効化します。
     */
    @Inject(method = "shouldApplyEffectTickThisTick", at = @At("HEAD"), cancellable = true)
    private void hardmore$disablePoisonDamageCheck(int duration, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == MobEffects.POISON.value()) {
            cir.setReturnValue(false);
        }
    }
}
