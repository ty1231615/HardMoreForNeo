package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.plugin.hardmore.entities.ModEntities;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.plugin.hardmore.entities.custom.wither.HealingEndCrystal;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.utility.utility;

public class SummonHealOrbSkill extends AbstractSkill {

    public SummonHealOrbSkill(Mob self, double probability, int activeTime, int additionCooltime) {
        super(self, probability, activeTime, additionCooltime);
    }

    @Override
    public double GetProbability() {
        return super.GetProbability() + (1.0 - self.getHealth() / self.getMaxHealth()) * 50 ;
    }

    @Override
    public boolean canUse() {
        return super.canUse() && InSight(self.getTarget());
    }

    public static void spawnCrystal(LivingEntity target) {
        if (target.level() instanceof ServerLevel level) {

            level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getEyeY(), target.getZ(), 300, 0, 0, 0, 5);
            level.playSound(null, target, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.5F, 1F);

            EndCrystal healOrb = new HealingEndCrystal(
                    ModEntities.HEALING_ORB.get(),
                    level,
                    new Progress(0, 25, 1),
                    1F,
                    utility.random.nextInt(5,50),
                    target,
                    utility.random.nextInt(5,30),
                    utility.random.nextFloat(0,360),
                    utility.random.nextFloat(0,360),
                    (utility.random.nextFloat() - 0.5F) * 10,
                    (utility.random.nextFloat() - 0.5F) * 10
            );
            healOrb.setShowBottom(false);
            level.addFreshEntity(healOrb);
        }
    }

    @Override
    public void start() {

        for ( int i = 0; i < utility.random.nextInt(1,7); i++) {
            spawnCrystal(self);
        }

    }
}
