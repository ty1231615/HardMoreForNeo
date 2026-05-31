package org.plugin.hardmore.mixins;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.EvokerFangs;
import org.plugin.hardmore.effects.ModEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EvokerFangs.class)
public abstract class EvokerFangsMixin {

    @Inject(method = "dealDamageTo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private void hardmore$applyLaceration(LivingEntity target, CallbackInfo ci) {
        EvokerFangs fangs = (EvokerFangs) (Object) this;
        if (fangs.getTags().contains("hardmore_laceration")) {
            // 裂傷10秒 (200 ticks) 付与
            target.addEffect(new MobEffectInstance(ModEffects.laceration, 200, 0));
        }
    }
}
