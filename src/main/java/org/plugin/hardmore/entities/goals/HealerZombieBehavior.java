package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.utility.utility;

/**
 * HealerZombieBehavior: AI for Healer Zombie (Converted to Goal)
 * Smarter targeting, improved healing logic, and better visual feedback.
 */
public class HealerZombieBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private int healCooldown;
    private int pathingDelay;
    private LivingEntity healingTarget;

    public HealerZombieBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (utility.random.nextInt(20) == 1) {
            return this.entity.getTags().contains("hardmore_zombie_role_healer") && this.entity.isAlive() && updateHealingTarget((ServerLevel) this.entity.level());
        }
        return false;
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        LivingEntity enemyTarget = this.entity.getTarget();

        // 1. Find the ally most in need of healing (lowest health percentage)
        updateHealingTarget(level);

        if (--this.pathingDelay <= 0) {
            this.pathingDelay = 10 + this.entity.getRandom().nextInt(10);
            
            // 2. Movement Logic
            if (enemyTarget != null && this.entity.distanceToSqr(enemyTarget) < 100.0) {
                // Too close to enemy! Try to flee.
                if (this.entity instanceof PathfinderMob pathfinder) {
                    Vec3 fleePos = DefaultRandomPos.getPosAway(pathfinder, 12, 7, enemyTarget.position());
                    if (fleePos != null) {
                        this.entity.getNavigation().moveTo(fleePos.x, fleePos.y, fleePos.z, 1.3);
                        this.pathingDelay = 30;
                    }
                }
            } else if (this.healingTarget != null) {
                // Move towards the needy ally
                double distToAlly = this.entity.distanceToSqr(this.healingTarget);
                if (distToAlly > 25.0) { // Stay within 5 blocks
                    this.entity.getNavigation().moveTo(this.healingTarget, 1.2);
                } else if (distToAlly < 9.0) { // But don't crowd them
                    if (this.entity instanceof PathfinderMob pathfinder) {
                        Vec3 backOffPos = DefaultRandomPos.getPosAway(pathfinder, 5, 3, this.healingTarget.position());
                        if (backOffPos != null) {
                            this.entity.getNavigation().moveTo(backOffPos.x, backOffPos.y, backOffPos.z, 1.0);
                        }
                    }
                }
            } else if (enemyTarget != null && this.entity.distanceToSqr(enemyTarget) > 400.0) {
                // If no allies need healing and enemy is far, move closer to the front lines
                this.entity.getNavigation().moveTo(enemyTarget, 1.0);
                this.pathingDelay = 60;
            }
        }

        // 3. Look at target (prioritize healing target)
        if (this.healingTarget != null) {
            this.entity.getLookControl().setLookAt(this.healingTarget, 30.0F, 30.0F);
        } else if (enemyTarget != null) {
            this.entity.getLookControl().setLookAt(enemyTarget, 30.0F, 30.0F);
        }

        // 4. Healing Logic
        if (--this.healCooldown <= 0) {
            List<Mob> allies = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(12.0),
                e -> e instanceof Enemy && e != entity && e.isAlive());

            boolean healedAny = false;
            for (Mob ally : allies) {
                if (ally.getHealth() < ally.getMaxHealth()) {
                    float healAmount = 2.0f + (ally.getMaxHealth() * 0.05f); // Base + 5% max HP
                    ally.heal(healAmount);
                    if (ally.equals(this.healingTarget) && ally.getMaxHealth() == ally.getHealth()) {
                        this.healingTarget = null;
                    }
                    
                    // Buffs
                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
                    if (ally.getHealth() < ally.getMaxHealth() * 0.3) {
                        ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
                    }

                    // Visual feedback for each healed ally
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, ally.getX(), ally.getY() + ally.getBbHeight() * 0.5, ally.getZ(), 8, 0.4, 0.4, 0.4, 0.05);
                    healedAny = true;
                }
            }

            if (healedAny) {
                level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 0.8f, 2.0f);
                
                // Visual feedback for the healer
                for (int i = 0; i < 10; i++) {
                    double angle = i * Math.PI * 2 / 10;
                    double dx = Math.cos(angle) * 1.5;
                    double dz = Math.sin(angle) * 1.5;
                    level.sendParticles(ParticleTypes.HEART, this.entity.getX() + dx, this.entity.getY() + 1.5, this.entity.getZ() + dz, 1, 0, 0, 0, 0);
                }

                this.healCooldown = 40; // Reduced cooldown for better support
            } else {
                this.healCooldown = 20; // Check again soon
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return Objects.nonNull(this.healingTarget);
    }

    private boolean updateHealingTarget(ServerLevel level) {
        List<Mob> candidates = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(20.0),
            e -> e instanceof Enemy && e != entity && e.isAlive() && e.getHealth() < e.getMaxHealth());

        Mob mostNeedy = null;
        float lowestHealthPercent = 1.0f;

        for (Mob candidate : candidates) {
            float percent = candidate.getHealth() / candidate.getMaxHealth();
            if (percent < lowestHealthPercent) {
                lowestHealthPercent = percent;
                mostNeedy = candidate;
            }
        }

        this.healingTarget = mostNeedy;
        return Objects.nonNull(mostNeedy);
    }
}
