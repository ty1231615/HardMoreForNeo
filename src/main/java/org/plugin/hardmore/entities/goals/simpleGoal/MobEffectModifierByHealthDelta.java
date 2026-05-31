package org.plugin.hardmore.entities.goals.simpleGoal;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

public class MobEffectModifierByHealthDelta extends Goal {

    public LivingEntity entity;
    public float healthDelta;
    public MobEffectInstance effect;

    public MobEffectModifierByHealthDelta(LivingEntity entity, float healthDelta, MobEffectInstance effect) {
        this.entity = entity;
        this.healthDelta = healthDelta;
        this.effect = effect;
    }

    @Override
    public void start() {
        if (canApply()) {
            entity.addEffect(effect, entity);
        }
    }

    @Override
    public boolean canUse() {
        return canApply() && entity.getHealth() / entity.getMaxHealth() <= healthDelta;
    }

    public boolean canApply() {
        return entity != null && entity.isAlive();
    }
}
