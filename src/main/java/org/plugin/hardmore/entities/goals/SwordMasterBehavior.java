package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.phys.Vec3;

















/**
 * SwordMasterBehavior: ｣｣∵∵ｨｒｋAI (SBL Refactored)
 */
public class SwordMasterBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private int skillCooldown;
    private int comboStep = 0;
    private int comboTicks = 0;

    public SwordMasterBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        return this.entity.getTags().contains("hardmore_zombie_role_swordmaster") &&
               this.entity.getTarget() != null;
    }

    @Override
    public void tick() {
        if (!(this.entity.level() instanceof ServerLevel level)) return;
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        double distSqr = this.entity.distanceToSqr(target);
        this.entity.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (this.skillCooldown > 0) {
            this.skillCooldown--;
        }

        // ｳｳｶｶｸｭ
        if (this.comboStep > 0) {
            this.tickCombo(level, entity, target);
            return;
        }

        if (this.skillCooldown <= 0) {
            if (distSqr < 9.0) {
                // ｳｷ: ｳｳ∪｢ｨ
                if (this.entity.getRandom().nextBoolean()) {
                    this.startCombo();
                } else {
                    this.performWhirlwind(level, entity);
                }
                return;
            } else if (distSqr < 100.0 && distSqr > 16.0) {
                // ｭ: ｲｬ
                this.performDashSlash(entity, target);
                return;
            }
        }

        // ｸｸｻ→ｺｬｻ
        if (distSqr > 4.0) {
            this.entity.getNavigation().moveTo(target, 1.3); // SwordMasterｯ＠＞
        } else {
            this.entity.getNavigation().stop();
            // ｺｬｻｼΛｮｻｒ｣ｼ
            if (this.entity.getRandom().nextInt(10) == 0) {
                this.entity.swing(InteractionHand.MAIN_HAND);
                this.entity.doHurtTarget(target);
            }
        }
    }

    private void startCombo() {
        this.comboStep = 1;
        this.comboTicks = 0;
    }

    private void tickCombo(ServerLevel level, E entity, LivingEntity target) {
        this.comboTicks++;
        if (this.comboTicks % 5 == 0) { // 0.25｣
            this.entity.swing(InteractionHand.MAIN_HAND);
            if (this.entity.distanceToSqr(target) < 9.0) {
                // ｻｯａ (ｸｸｮ50%)
                target.hurt(this.entity.damageSources().mobAttack(entity), (float)this.entity.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.5F);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0, 0, 0, 0);
            }
            this.comboStep++;
            if (this.comboStep > 3) { // 3｣ｺ
                this.comboStep = 0;
                this.skillCooldown = 40;
            }
        }
    }

    private void performDashSlash(E entity, LivingEntity target) {
        Vec3 dashVec = target.position().subtract(this.entity.position()).normalize().scale(1.5);
        this.entity.setDeltaMovement(dashVec.x, 0.2, dashVec.z);
        this.entity.swing(InteractionHand.MAIN_HAND);
        
        this.entity.level().playSound(null, this.entity.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 1.5F);
        this.skillCooldown = 60;
    }

    private void performWhirlwind(ServerLevel level, E entity) {
        this.entity.swing(InteractionHand.MAIN_HAND);
        List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class, this.entity.getBoundingBox().inflate(3.5),
            e -> e != entity && !e.isAlliedTo(entity));
        
        for (LivingEntity enemy : enemies) {
            enemy.hurt(this.entity.damageSources().mobAttack(entity), 3.0F);
            enemy.knockback(0.8, this.entity.getX() - enemy.getX(), this.entity.getZ() - enemy.getZ());
        }

        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI * 2 / 8;
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, this.entity.getX() + Math.cos(angle) * 2, this.entity.getY() + 1.0, this.entity.getZ() + Math.sin(angle) * 2, 1, 0, 0, 0, 0);
        }
        level.playSound(null, this.entity.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 0.8F);
        this.skillCooldown = 80;
    }
}