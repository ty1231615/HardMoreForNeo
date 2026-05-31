package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;


public class SingularityCreeperBehavior<E extends Creeper> extends Goal {
    protected final E entity;
    public SingularityCreeperBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        if (!this.entity.getTags().contains("hardmore_creeper_role_singularity")) return false;
        LivingEntity target = this.entity.getTarget();
        return target != null && this.entity.distanceToSqr(target) < 25.0;
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        double distSqr = this.entity.distanceToSqr(target);

        if (distSqr < 49.0) {
            this.entity.setSwellDir(1);
            this.pullEntities(level, entity);
        }

        if (distSqr > 1.0) {
            this.entity.getNavigation().moveTo(target, 1.3);
        }
    }

    private void pullEntities(ServerLevel level, E entity) {
        level.sendParticles(ParticleTypes.PORTAL, this.entity.getX(), this.entity.getY() + 1.0, this.entity.getZ(), 10, 0.5, 0.5, 0.5, -0.5);
        if (this.entity.tickCount % 5 == 0) {
            level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.5f, 0.5f);
        }

        List<Entity> nearby = level.getEntities(entity, this.entity.getBoundingBox().inflate(7.0), e -> e instanceof LivingEntity);
        for (Entity e : nearby) {
            Vec3 vec = this.entity.position().subtract(e.position()).normalize().scale(0.2);
            e.setDeltaMovement(e.getDeltaMovement().add(vec));
            e.hurtMarked = true;
        }
    }
}