package org.plugin.hardmore.entities.goals;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.projectiles.GrenadeEntity;

import java.util.EnumSet;
import java.util.List;

/**
 * GrenadierZombieBehavior: Revamped strategic AI for Grenadier Zombie.
 * Alternates between Ranged (Grenade) and Melee phases.
 */
public class GrenadierZombieBehavior<E extends Mob> extends Goal {
    
    private enum Action {
        TOSS,           // 1-3 high arc grenades
        CLUSTER,        // Scattering grenades
        SMOKE,          // Tactical retreat
        BARRAGE,        // Rapid fire
        MELEE           // Aggressive pursuit
    }

    protected final E entity;
    private int cooldown;
    private Action currentAction = Action.MELEE;
    private int actionTicks;
    private int attackInterval;

    public GrenadierZombieBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return entity.getTags().contains("hardmore_zombie_role_grenadier") &&
               entity.getTarget() != null && entity.isAlive();
    }

    @Override
    public void tick() {
        LivingEntity target = entity.getTarget();
        if (target == null) return;

        double distSqr = entity.distanceToSqr(target);
        entity.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // Movement Phase Logic
        if (this.currentAction == Action.MELEE) {
            // Aggressive Pursuit
            entity.getNavigation().moveTo(target, 1.0);
            if (distSqr <= 4.0 && --this.attackInterval <= 0) {
                entity.swing(InteractionHand.MAIN_HAND);
                entity.doHurtTarget(target);
                this.attackInterval = 20;
            }
        } else {
            // Ranged / Tactical Positioning
            if (distSqr < 49.0) { // Too close
                entity.getNavigation().moveTo(entity.getX() - (target.getX() - entity.getX()), 
                                               entity.getY(), 
                                               entity.getZ() - (target.getZ() - entity.getZ()), 1.2);
            } else if (distSqr > 256.0) { // Keep reasonable distance
                entity.getNavigation().moveTo(target, 1.0);
            } else {
                entity.getNavigation().stop();
            }
        }

        if (this.actionTicks > 0) {
            this.executeAction(target);
            this.actionTicks--;
            return;
        }

        if (--this.cooldown <= 0) {
            this.selectAction(distSqr);
        }
    }

    private void selectAction(double distSqr) {
        double rnd = entity.getRandom().nextDouble();
        
        if (this.currentAction == Action.MELEE) {
            // Transition from Melee to Ranged
            if (rnd < 0.6) {
                this.currentAction = Action.TOSS;
                this.actionTicks = 1;
                this.cooldown = 40 + entity.getRandom().nextInt(40);
            } else if (rnd < 0.8) {
                this.currentAction = Action.CLUSTER;
                this.actionTicks = 1;
                this.cooldown = 80;
            } else {
                this.currentAction = Action.BARRAGE;
                this.actionTicks = 40;
                this.cooldown = 100;
            }
        } else {
            // Transition from Ranged to Melee or Tactical
            if (distSqr < 64.0 && rnd < 0.5) {
                this.currentAction = Action.SMOKE;
                this.actionTicks = 1;
                this.cooldown = 30; // Quick smoke to transition
            } else {
                this.currentAction = Action.MELEE;
                this.cooldown = 100 + entity.getRandom().nextInt(100);
            }
        }
    }

    private void executeAction(LivingEntity target) {
        ServerLevel level = (ServerLevel) entity.level();
        
        switch (this.currentAction) {
            case TOSS:
                int count = 1 + entity.getRandom().nextInt(3); // 1-3個を一気に投げる
                for (int i = 0; i < count; i++) {
                    // 各弾に大きな水平方向のばらつきを与え、一斉に発射
                    float spreadX = (entity.getRandom().nextFloat() - 0.5f) * 4.0f;
                    float spreadZ = (entity.getRandom().nextFloat() - 0.5f) * 4.0f;
                    throwGrenade(target, 0.75f, spreadX, spreadZ);
                }
                break;
                
            case CLUSTER:
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1.0f, 1.5f);
                for (int i = 0; i < 6; i++) {
                    float spreadX = (entity.getRandom().nextFloat() - 0.5f) * 3.0f;
                    float spreadZ = (entity.getRandom().nextFloat() - 0.5f) * 3.0f;
                    throwGrenade(target, 0.6f + entity.getRandom().nextFloat() * 0.3f, spreadX, spreadZ);
                }
                break;
                
            case SMOKE:
                level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, entity.getX(), entity.getY(), entity.getZ(), 50, 2.0, 1.0, 2.0, 0.05);
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.5f, 2.0f);
                GrenadeEntity g = new GrenadeEntity(level, entity);
                g.setPos(entity.getX(), entity.getY() + 1.0, entity.getZ());
                g.shoot(0, 0.2, 0, 0.2f, 0);
                level.addFreshEntity(g);
                this.currentAction = Action.MELEE; // Smoke often leads to a melee charge or re-positioning
                break;
                
            case BARRAGE:
                if (this.actionTicks % 8 == 0) {
                    throwGrenade(target, 0.95f);
                }
                break;
                
            case MELEE:
                // Melee is handled in tick()
                break;
        }
    }

    private void throwGrenade(LivingEntity target, float speed) {
        throwGrenade(target, speed, 0, 0);
    }

    private void throwGrenade(LivingEntity target, float speed, float offsetX, float offsetZ) {
        ServerLevel level = (ServerLevel) entity.level();
        GrenadeEntity grenade = new GrenadeEntity(level, entity);
        grenade.setPos(entity.getX(), entity.getY() + 1.5, entity.getZ());
        
        double d0 = target.getX() - entity.getX() + offsetX;
        double d1 = target.getY(0.33D) - grenade.getY();
        double d2 = target.getZ() - entity.getZ() + offsetZ;
        double d3 = Math.sqrt(d0 * d0 + d2 * d2);
        
        // 個々のグレネードに大きなバラツキを付与 (不正確さを3.0F -> 15.0Fへ)
        // さらに滞空時間のランダム性を高めるために垂直オフセットと速度に揺らぎを入れる
        float verticalVariation = 0.5F + entity.getRandom().nextFloat() * 0.3F; // 0.5 ~ 0.8
        float speedVariation = 0.7F + entity.getRandom().nextFloat() * 0.3F; // 0.7 ~ 1.0
        
        grenade.shoot(d0, d1 + d3 * verticalVariation, d2, speed * speedVariation, 15.0F);
        
        level.addFreshEntity(grenade);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.EGG_THROW, SoundSource.HOSTILE, 1.0F, 0.5F);
    }
}
