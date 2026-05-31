package org.plugin.hardmore.mixins;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.plugin.hardmore.utility.StatusEffectManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.effect.InfestedMobEffect")
public abstract class InfestedMobEffectMixin {

    @Inject(method = "onMobHurt", at = @At("HEAD"), remap = false)
    private void hardmore$captureHost(LivingEntity entity, int amplifier, DamageSource source, float amount, CallbackInfo ci) {
        StatusEffectManager.currentInfestedHost.set(entity);
    }

    @Inject(method = "onMobHurt", at = @At("TAIL"), remap = false)
    private void hardmore$releaseHost(LivingEntity entity, int amplifier, DamageSource source, float amount, CallbackInfo ci) {
        StatusEffectManager.currentInfestedHost.remove();
    }
}
