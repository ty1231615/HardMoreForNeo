package org.plugin.hardmore.mixins;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    /**
     * エンダードラゴンがHP 10%未満になった際、あらゆる回復（setHealthによる直接更新含む）をブロックします。
     */
    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true)
    private void hardmore$preventDragonHealing(float health, CallbackInfo ci) {
        if ((Object) this instanceof EnderDragon dragon) {
            float currentHealth = dragon.getHealth();
            // 初期スポーン時（hardmore_strengthenedタグ付与前）のセットアップを妨げないようにする
            // また、既にスポーンしており（HP > 0）、かつ個体別の 'hardmore_no_healing' タグを持っていかHPが10%未満の場合に、HPが増える操作をキャンセル
            if (currentHealth > 0 && health > currentHealth && dragon.getTags().contains("hardmore_strengthened")) {
                if (dragon.getTags().contains("hardmore_no_healing") || currentHealth < dragon.getMaxHealth() * 0.1F) {
                    ci.cancel();
                }
            }
        }
    }
}
