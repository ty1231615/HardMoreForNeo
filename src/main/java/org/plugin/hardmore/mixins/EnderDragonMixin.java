package org.plugin.hardmore.mixins;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragon.class)
public abstract class EnderDragonMixin {

    /**
     * エンダードラゴンのAIステップに割り込みます。
     * ドラゴンは通常のMobと異なりGoalSelectorを自動でTickしないため、ここで強制的に実行します。
     */
    @Inject(method = "aiStep", at = @At("HEAD"))
    private void hardmore$tickCustomAI(CallbackInfo ci) {
        EnderDragon dragon = (EnderDragon) (Object) this;
        if (!dragon.level().isClientSide && dragon instanceof Mob mob) {
            mob.targetSelector.tick();
            mob.goalSelector.tick();
        }
    }
}
