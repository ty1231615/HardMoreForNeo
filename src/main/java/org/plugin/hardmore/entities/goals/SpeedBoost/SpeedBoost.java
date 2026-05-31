package org.plugin.hardmore.entities.goals.SpeedBoost;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.goals.otherDelta.MobEffectDelta;

public class SpeedBoost extends RangedSkill {


    public MobEffectDelta DELTA;

    public SpeedBoost(Mob self, double activeRange, double probability, int activeTime, int additionCooltime, MobEffectDelta delta) {
        super(self, activeRange, probability, activeTime, additionCooltime);
        this.DELTA = delta;

    }

    @Override
    public boolean canUse() {
        return super.canUse() && !self.hasEffect(MobEffects.MOVEMENT_SPEED);
    }

    @Override
    public void start() {
        self.addEffect(
                new MobEffectInstance(
                        MobEffects.MOVEMENT_SPEED,
                        DELTA.duration,
                        DELTA.amplifier
                ),
                self
        );

        self.addEffect(
                new MobEffectInstance(
                        MobEffects.GLOWING,
                        DELTA.duration,
                        1
                ),
                self
        );

        ServerLevel world = (ServerLevel) self.getCommandSenderWorld();

        world.sendParticles(
                ParticleTypes.PORTAL,
                self.getX(), self.getY() + self.getEyeY(), self.getZ(),
                30,
                0.0, 0.0, 0.0, 0.1
        );

        world.playSound(
                null,
                self.getX(),self.getEyeY(),self.getZ(),
                SoundEvents.FIREWORK_ROCKET_LAUNCH,
                self.getSoundSource(),
                1.0F, 1.5F
        );
    }
}
