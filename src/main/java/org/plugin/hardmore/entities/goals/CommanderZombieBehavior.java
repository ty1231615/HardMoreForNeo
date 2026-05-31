package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

















/**
 * CommanderZombieBehavior: ｨｲｮｲ↓ｻｸ☆(SBL Refactored)
 */
public class CommanderZombieBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private int buffCooldown;
    private int pathingDelay;

    public CommanderZombieBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        return this.entity.getTags().contains("hardmore_zombie_role_commander") &&
               (this.entity.getTarget() != null || this.entity.getTarget() != null);
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        double distSqr = this.entity.distanceToSqr(target);
        List<Mob> allies = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(10.0),
            e -> e != entity && e.isAlive() && e instanceof net.minecraft.world.entity.monster.Enemy);

        // --- ｦｻΟｸ ---
        if (--this.pathingDelay <= 0) {
            this.pathingDelay = 10;
            if (!allies.isEmpty()) {
                // ｲ′ｋｴ→※ｼ05Οｺｦ
                if (distSqr < 100.0) { // 10mｪｪｋ
                    Vec3 backPos = DefaultRandomPos.getPosAway((net.minecraft.world.entity.PathfinderMob) entity, 10, 7, target.position());
                    if (backPos != null) {
                        this.entity.getNavigation().moveTo(backPos.x, backPos.y, backPos.z, 1.2);
                    }
                } else if (distSqr > 225.0) { // 15m･↑ｿ▼
                    this.entity.getNavigation().moveTo(target, 1.0);
                } else {
                    this.entity.getNavigation().stop();
                }
            }
        }

        this.entity.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // --- ｸΟｸ ---
        if (--this.buffCooldown <= 0) {
            for (Mob ally : allies) {
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 1));
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 2));
                // ｨｯｼ
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.ANGRY_VILLAGER, ally.getX(), ally.getY() + 2.0, ally.getZ(), 3, 0.2, 0.2, 0.2, 0.0);
            }
            this.buffCooldown = 100;
        }
    }
}