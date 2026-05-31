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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;



















public class NovaCreeperBehavior<E extends Creeper> extends Goal {
    protected final E entity;
    public NovaCreeperBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        if (!this.entity.getTags().contains("hardmore_creeper_role_nova")) return false;
        LivingEntity target = this.entity.getTarget();
        return target != null && this.entity.distanceToSqr(target) < 9.0;
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        double distSqr = this.entity.distanceToSqr(target);
        if (distSqr < 4.0) {
            this.triggerNova(level, entity);
            this.entity.discard();
        } else {
            this.entity.getNavigation().moveTo(target, 1.2);
            this.entity.setSwellDir(1);
        }
    }

    private void triggerNova(ServerLevel level, E entity) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.entity.getX(), this.entity.getY(), this.entity.getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SONIC_BOOM, this.entity.getX(), this.entity.getY() + 1.0, this.entity.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0f, 2.0f);
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0f, 1.5f);

        List<Mob> allies = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(20.0),
            e -> e instanceof Enemy && e != entity);

        for (Mob ally : allies) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            level.sendParticles(ParticleTypes.GLOW, ally.getX(), ally.getY() + 1.0, ally.getZ(), 10, 0.5, 0.5, 0.5, 0.1);
        }
    }
}