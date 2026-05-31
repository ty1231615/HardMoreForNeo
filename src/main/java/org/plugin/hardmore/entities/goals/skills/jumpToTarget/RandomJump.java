package org.plugin.hardmore.entities.goals.skills.jumpToTarget;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

public class RandomJump extends JumpToTarget {

    public RandomJump(Mob entity, double probability, int activeTime, int additionCooltime, JumpToTargetDelta delta) {
        super(entity, probability, activeTime, additionCooltime, delta);
    }

    @Override
    public boolean canUse() {
        return super.canUse() && self.onGround() && InSight(self.getTarget());
    }

    @Override
    public void start() {
        self.getJumpControl().jump();

        ServerLevel world = (ServerLevel) self.getCommandSenderWorld();

        world.sendParticles(
                ParticleTypes.CLOUD,
                self.getX(), self.getY(), self.getZ(),
                15,
                0.0, 0.0, 0.0, 0.04
        );

        world.playSound(
                null,
                self.getX(),self.getY(), self.getZ(),
                SoundEvents.BREEZE_JUMP,
                self.getSoundSource(),
                1.0F,
                0.7F
        );

        double dx = (world.random.nextDouble() - 0.5) * DELTA.JumpScale;
        double dz = (world.random.nextDouble() - 0.5) * DELTA.JumpScale;

        self.setDeltaMovement(
                dx,
                DELTA.JumpHeight,
                dz
        );
    }
}
