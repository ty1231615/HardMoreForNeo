package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;


















public class SmokerCreeperBehavior<E extends Creeper> extends Goal {
    protected final E entity;
    public SmokerCreeperBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        if (!this.entity.getTags().contains("hardmore_creeper_role_smoker")) return false;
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
            this.triggerSmoke(level, entity);
            this.entity.discard();
        } else {
            this.entity.getNavigation().moveTo(target, 1.2);
            this.entity.setSwellDir(1);
        }
    }

    private void triggerSmoke(ServerLevel level, E entity) {
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0f, 0.5f);
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2.0f, 0.5f);

        for (int i = 0; i < 100; i++) {
            double rx = (level.random.nextDouble() - 0.5) * 8.0;
            double ry = (level.random.nextDouble()) * 4.0;
            double rz = (level.random.nextDouble() - 0.5) * 8.0;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.entity.getX() + rx, this.entity.getY() + ry, this.entity.getZ() + rz, 1, 0, 0, 0, 0.01);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, this.entity.getX() + rx, this.entity.getY() + ry, this.entity.getZ() + rz, 1, 0, 0, 0, 0.05);
        }

        List<Player> players = level.getEntitiesOfClass(Player.class, this.entity.getBoundingBox().inflate(10.0));
        for (Player p : players) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        }
    }
}