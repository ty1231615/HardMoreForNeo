package org.plugin.hardmore.effects;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraft.world.entity.LivingEntity;

public class BerserkerEffect extends MobEffect {
    public BerserkerEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF4500); // OrangeRed color
        // 攻撃速度を劇的に上昇させる (レベル1ごとに+1000%など)
        this.addAttributeModifier(Attributes.ATTACK_SPEED,
                ResourceLocation.fromNamespaceAndPath("hardmore", "berserker_attack_speed"),
                10.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        // レベル2 (amplifier >= 1) の場合、体を光らせる
        if (amplifier >= 1) {
            entity.setGlowingTag(true);
        }
        return true;
    }

    @Override
    public void onMobRemoved(LivingEntity livingEntity, int amplifier, Entity.RemovalReason reason) {
        if (amplifier >= 1) {
            livingEntity.setGlowingTag(false);
        }
        super.onMobRemoved(livingEntity, amplifier, reason);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }
}
