package org.plugin.hardmore.mixins;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class VillagerMixin {

    @Inject(method = "thunderHit", at = @At("HEAD"), cancellable = true)
    private void onThunderHit(ServerLevel level, LightningBolt lightningBolt, CallbackInfo ci) {
        Villager villager = (Villager) (Object) this;
        if (villager.getName().getString().equals("dummy")) {
            ci.cancel();
        }
    }
}
