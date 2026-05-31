package org.plugin.hardmore.entities.goals.skills.jumpToTarget;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;

public class JumpToTarget extends RangedSkill {

    public JumpToTargetDelta DELTA;

    public JumpToTarget(Mob entity, double probability, int activeTime, int additionCooltime, JumpToTargetDelta delta) {
        super(entity, delta.ActiveRange, probability, activeTime, additionCooltime);
        this.DELTA = delta;
    }

    @Override
    public boolean canUse() {
        return super.canUse() && self.onGround() && InSight(self.getTarget());
    }

    public void jump(LivingEntity to, JumpToTargetDelta delta) {

        double jumpHeight = delta.JumpHeight;
        double jumpScale = delta.JumpScale;

        double dx = to.getX() - self.getX();
        double dy = to.getY() - self.getY();
        double dz = to.getZ() - self.getZ();

        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance > 0) {
            dx /= distance;
            dy /= distance;
            dz /= distance;
        }

        self.setDeltaMovement(dx * jumpScale, jumpHeight, dz * jumpScale);

    }

    @Override
    public void start() {
        super.start();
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

        jump(self.getTarget(), this.DELTA);
    }
}
