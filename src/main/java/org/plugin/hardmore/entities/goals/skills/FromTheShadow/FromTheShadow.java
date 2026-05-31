package org.plugin.hardmore.entities.goals.skills.FromTheShadow;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.otherDelta.MobEffectDelta;

public class FromTheShadow extends AbstractSkill {

    public MobEffectDelta DELTA;

    public FromTheShadow(Mob self, double probability, int activeTime, int additionCooltime, MobEffectDelta delta) {
        super(self, probability, activeTime, additionCooltime);
        this.DELTA = delta;
    }

    @Override
    public boolean init() {
        return true;
    }

    @Override
    public boolean canUse() {
        return super.canUse() && !self.hasEffect(MobEffects.INVISIBILITY);
    }

    @Override
    public void tick() {
        if (!baseRule()) { return; }

        ServerLevel world = (ServerLevel) self.getCommandSenderWorld();

        world.sendParticles(
                ParticleTypes.GLOW_SQUID_INK,
                self.getX(), self.getY() + 0.5, self.getZ(),
                1,
                0.0, 0.0, 0.0,
                0.0
        );
    }

    @Override
    public void start() {

        ServerLevel world = (ServerLevel) self.getCommandSenderWorld();

        self.addEffect(
                new MobEffectInstance(
                        MobEffects.INVISIBILITY,
                        DELTA.duration,
                        DELTA.amplifier
                ),
                self
        );

        world.sendParticles(
                ParticleTypes.WITCH,
                self.getX(), self.getEyeY(), self.getZ(),
                30,
                0.0, 0.0, 0.0,
                0.3
        );

        world.playSound(
                null,
                self.getX(), self.getEyeY(), self.getZ(),
                SoundEvents.ENDERMAN_TELEPORT,
                self.getSoundSource(),
                1.5F,
                0.5F
        );
    }

}
