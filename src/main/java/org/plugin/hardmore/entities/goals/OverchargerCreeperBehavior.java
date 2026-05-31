package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;


public class OverchargerCreeperBehavior<E extends Creeper> extends Goal {
    protected final E entity;
    public OverchargerCreeperBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        if (!this.entity.getTags().contains("hardmore_creeper_role_overcharger")) return false;
        LivingEntity target = this.entity.getTarget();
        return target != null && this.entity.distanceToSqr(target) < 16.0;
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        double distSqr = this.entity.distanceToSqr(target);
        if (distSqr < 4.0) {
            this.triggerOvercharge(level, entity);
            this.entity.discard();
        } else {
            this.entity.getNavigation().moveTo(target, 1.2);
            this.entity.setSwellDir(1);
        }
    }

    private void triggerOvercharge(ServerLevel level, E entity) {
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.0f, 2.0f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.entity.getX(), this.entity.getY() + 1.0, this.entity.getZ(), 50, 1.0, 1.0, 1.0, 0.2);

        List<Creeper> neighbors = level.getEntitiesOfClass(Creeper.class, this.entity.getBoundingBox().inflate(8.0),
            c -> c != entity && c.isAlive());

        for (Creeper neighbor : neighbors) {
            LightningBolt dummyBolt = EntityType.LIGHTNING_BOLT.create(level);
            if (dummyBolt != null) {
                neighbor.thunderHit(level, dummyBolt);
            }
        }
    }
}