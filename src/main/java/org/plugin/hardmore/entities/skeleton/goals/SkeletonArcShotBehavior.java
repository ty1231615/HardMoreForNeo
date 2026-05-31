package org.plugin.hardmore.entities.skeleton.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;



















/**
 * SkeletonArcShotBehavior:  (SBL Refactored)
 */
public class SkeletonArcShotBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private int attackTime = -1;
    private double targetPitch;

    public SkeletonArcShotBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        LivingEntity target = this.entity.getTarget();
        if (target == null || !target.isAlive()) return false;
        
        ItemStack stack = this.entity.getItemInHand(InteractionHand.MAIN_HAND);
        if (!stack.is(Items.BOW)) return false;

        double dist = this.entity.distanceTo(target);
        boolean hasLineOfSight = this.entity.getSensing().hasLineOfSight(target);
        
        if (dist > 15.0 || !hasLineOfSight) {
            return findValidArcPitch(entity, target);
        }

        return false;
    }

    private boolean findValidArcPitch(E entity, LivingEntity target) {
        for (double angleDeg : new double[]{30, 45, 60}) {
            if (isArcClear(entity, target, angleDeg)) {
                this.targetPitch = -angleDeg;
                return true;
            }
        }
        return false;
    }

    private boolean isArcClear(E entity, LivingEntity target, double pitchDeg) {
        Vec3 pos = this.entity.getEyePosition();
        double yawRad = Math.toRadians(this.entity.getYRot() + 90);
        double pitchRad = Math.toRadians(-pitchDeg);
        
        double v = 3.0;
        Vec3 vel = new Vec3(
                Math.cos(yawRad) * Math.cos(pitchRad) * v,
                Math.sin(pitchRad) * v,
                Math.sin(yawRad) * Math.cos(pitchRad) * v
        );

        double g = 0.05;
        for (int i = 0; i < 60; i++) {
            Vec3 nextPos = pos.add(vel);
            BlockHitResult hit = this.entity.level().clip(new ClipContext(pos, nextPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
            if (hit.getType() == HitResult.Type.BLOCK) {
                return false;
            }
            if (nextPos.distanceToSqr(target.position().add(0, target.getBbHeight()*0.5, 0)) < 4.0) {
                return true;
            }
            if (nextPos.y < target.getY() - 2) break;
            pos = nextPos;
            vel = vel.add(0, -g, 0).scale(0.99);
        }
        return false;
    }

    @Override
    public void start() {
        this.entity.setAggressive(true);
    }

    @Override
    public void stop() {
        this.entity.setAggressive(false);
        this.attackTime = -1;
        this.entity.stopUsingItem();
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        this.entity.getLookControl().setLookAt(target.getX(), this.entity.getEyeY(), target.getZ());

        if (this.entity.isUsingItem()) {
            int i = this.entity.getTicksUsingItem();
            this.entity.setXRot((float) this.targetPitch);
            
            if (i >= 20) {
                this.entity.stopUsingItem();
                ItemStack bow = this.entity.getItemInHand(InteractionHand.MAIN_HAND);
                bow.releaseUsing(level, entity, bow.getUseDuration(entity) - 20);
                this.attackTime = 40 + this.entity.getRandom().nextInt(20);
            }
        } else {
            if (--this.attackTime <= 0) {
                if (findValidArcPitch(entity, target)) {
                    this.entity.startUsingItem(InteractionHand.MAIN_HAND);
                } else {
                    this.attackTime = 20;
                }
            }
        }
    }
}