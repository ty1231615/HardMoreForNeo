package org.plugin.hardmore.entities.skeleton.goals;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import org.plugin.hardmore.items.sniper.SniperItem;
import org.plugin.hardmore.utility.utility;

import java.util.EnumSet;

/**
 * RangedSniperAttackBehavior: Sniper AI (Converted to Goal)
 */
public class RangedSniperAttackBehavior<T extends Mob> extends Goal {
    protected final T entity;
    private final double speedModifier;
    private int attackIntervalMin;
    private int attackIntervalMax;
    private final float attackRadiusSqr;
    private int attackTime;
    private int seeTime;
    private boolean strafingClockwise;
    private boolean strafingBackwards;
    private int strafingTime;

    public RangedSniperAttackBehavior(T entity, double speed, int minInterval, int maxInterval, float radius) {
        this.entity = entity;
        this.speedModifier = speed;
        this.attackIntervalMin = minInterval;
        this.attackIntervalMax = maxInterval;
        this.attackRadiusSqr = radius * radius;
        this.attackTime = -1;
        this.strafingTime = -1;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    public void setMinAttackInterval(int attackCooldown) {
        this.attackIntervalMin = attackCooldown;
    }

    @Override
    public boolean canUse() {
        return this.entity.getTarget() != null && this.isHoldingSniper();
    }

    protected boolean isHoldingSniper() {
        return this.entity.isHolding((is) -> is.getItem() instanceof SniperItem);
    }

    @Override
    public void start() {
        this.entity.setAggressive(true);
    }

    @Override
    public void stop() {
        this.entity.setAggressive(false);
        this.seeTime = 0;
        this.attackTime = -1;
        this.entity.stopUsingItem();
    }

    @Override
    public boolean canContinueToUse() {
        return (this.canUse() || !this.entity.getNavigation().isDone());
    }

    @Override
    public void tick() {
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        double distSqr = this.entity.distanceToSqr(target.getX(), target.getY(), target.getZ());
        boolean hasLOS = this.entity.getSensing().hasLineOfSight(target);
        boolean wasInSight = this.seeTime > 0;
        
        if (hasLOS != wasInSight) {
            this.seeTime = 0;
        }

        if (hasLOS) {
            ++this.seeTime;
        } else {
            --this.seeTime;
        }

        if (!(distSqr > (double)this.attackRadiusSqr) && this.seeTime >= 20) {
            this.entity.getNavigation().stop();
            ++this.strafingTime;
        } else {
            this.entity.getNavigation().moveTo(target, this.speedModifier);
            this.strafingTime = -1;
        }

        if (this.strafingTime >= 20) {
            if ((double)this.entity.getRandom().nextFloat() < 0.3) {
                this.strafingClockwise = !this.strafingClockwise;
            }
            if ((double)this.entity.getRandom().nextFloat() < 0.3) {
                this.strafingBackwards = !this.strafingBackwards;
            }
            this.strafingTime = 0;
        }

        if (this.strafingTime > -1) {
            if (distSqr > (double)(this.attackRadiusSqr * 0.75F)) {
                this.strafingBackwards = false;
            } else if (distSqr < (double)(this.attackRadiusSqr * 0.25F)) {
                this.strafingBackwards = true;
            }
            this.entity.getMoveControl().strafe(this.strafingBackwards ? -0.5F : 0.5F, this.strafingClockwise ? 0.5F : -0.5F);
            this.entity.lookAt(target, 30.0F, 30.0F);
        } else {
            this.entity.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        if (this.entity.isUsingItem()) {
            if (!hasLOS && this.seeTime < -60) {
                this.entity.stopUsingItem();
            } else if (hasLOS) {
                int useTicks = this.entity.getTicksUsingItem();
                if (useTicks >= 20) {
                    this.entity.stopUsingItem();
                    InteractionHand hand = ProjectileUtil.getWeaponHoldingHand(this.entity, (item) -> item instanceof SniperItem);
                    ItemStack sniper = this.entity.getItemInHand(hand);
                    ServerLevel level = (ServerLevel) this.entity.level();
                    sniper.releaseUsing(level, this.entity, sniper.getUseDuration(this.entity) - 15);
                    this.attackTime = utility.random.nextInt(this.attackIntervalMin, this.attackIntervalMax + 1);
                }
            }
        } else if (--this.attackTime <= 0 && this.seeTime >= -60) {
            InteractionHand hand = ProjectileUtil.getWeaponHoldingHand(this.entity, (item) -> item instanceof SniperItem);
            this.entity.startUsingItem(hand);
            ServerLevel level = (ServerLevel) this.entity.level();
            level.playSound(null, this.entity.getX(), this.entity.getEyeY(), this.entity.getZ(), SoundEvents.COPPER_DOOR_OPEN, this.entity.getSoundSource(), 5.0F, 0.7F);
        }
    }
}
