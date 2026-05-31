package org.plugin.hardmore.effects;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.goals.SkillHandler;

public class Adrenaline extends MobEffect {

    public static final String MODIFIER_NAMESPACE = Hardmore.MODID + ":adrenaline_speed";
    private static final ResourceLocation ADRENALINE_SPEED_ID = ResourceLocation.tryParse(MODIFIER_NAMESPACE);

    public Adrenaline() {
        super(MobEffectCategory.BENEFICIAL, 0xCD2C58);
    }


    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, entity.getX(), entity.getEyeY(), entity.getZ(), 5, 0, 0, 0, 0.6);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void onEffectAdded(LivingEntity entity, int amplifier) {
        super.onEffectAdded(entity, amplifier);
        if (entity instanceof Mob mob) {
            AttributeInstance inst = mob.getAttribute(Attributes.MOVEMENT_SPEED);
            if (inst != null) {
                // 既存の modifier を先に除去してから追加する（重複を確実に避ける）
                try {
                    inst.removeModifier(ADRENALINE_SPEED_ID);
                } catch (Throwable ignored) { }

                double amount = - (amplifier + 1) * 0.01;
                AttributeModifier mod = new AttributeModifier(ADRENALINE_SPEED_ID, amount, AttributeModifier.Operation.ADD_VALUE);

                try {
                    inst.addTransientModifier(mod);
                } catch (IllegalArgumentException ignored) {
                    // 既に適用されている等のケースは無視（安全策）
                }
            }

            for (Goal goal : mob.goalSelector.getAvailableGoals()) {
                if (goal instanceof SkillHandler handler) {
                    handler.SkillProgress.INCREASE_MODIFIER.addModifier(MODIFIER_NAMESPACE, -amplifier - 1);
                }
            }
        }
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, entity.getX(), entity.getEyeY(), entity.getZ(), 50, 0, 0, 0, 0.2);
        }
    }

    public void onEffectRemoved(LivingEntity entity, int amplifier) {
        AttributeInstance inst = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst != null && inst.getModifier(ADRENALINE_SPEED_ID) != null) {
            inst.removeModifier(ADRENALINE_SPEED_ID);
        }
    }
}
