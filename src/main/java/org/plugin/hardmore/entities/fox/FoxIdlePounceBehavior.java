package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.phys.Vec3;













/**
 * Behavior for diving (pouncing) towards the ground when idle (SBL Refactored)
 */
public class FoxIdlePounceBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private Vec3 targetPos;
    private int timer;

    public FoxIdlePounceBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.isSleeping() || this.entity.isSitting()) return false;
        if (this.entity.getTarget() != null) return false;

        // Idle action (approx once every 25 seconds)
        if (this.entity.getRandom().nextInt(500) != 0) return false;

        // Target the ground within a 5-block radius
        BlockPos pos = this.entity.blockPosition().offset(
                this.entity.getRandom().nextInt(11) - 5,
                this.entity.getRandom().nextInt(3) - 1,
                this.entity.getRandom().nextInt(11) - 5
        );
        this.targetPos = Vec3.atCenterOf(pos);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        // Continue until before jump, in air, or just after landing
        return this.timer < 40 && (!this.entity.onGround() || this.timer < 15);
    }

    @Override
    public void start() {
        this.timer = 0;
        if (targetPos != null) {
            this.entity.getLookControl().setLookAt(targetPos.x, targetPos.y, targetPos.z);
        }
    }

    @Override
    public void tick() {
        this.timer++;
        // Always look at the target
        if (targetPos != null) {
            this.entity.getLookControl().setLookAt(targetPos.x, targetPos.y, targetPos.z);
        }
        
        // Jump after a short buildup (approx 10 ticks)
        if (this.timer == 10) {
            this.entity.setIsPouncing(true);
            
            // Calculate vector towards target and jump
            if (targetPos != null) {
                Vec3 dir = targetPos.subtract(this.entity.position());
                Vec3 jumpVec = new Vec3(dir.x, 0, dir.z).normalize().scale(0.6D).add(0, 0.45D, 0);
                this.entity.jumpFromGround();
                this.entity.setDeltaMovement(jumpVec);
            }
        }
    }

    @Override
    public void stop() {
        this.entity.setIsPouncing(false);
        this.targetPos = null;
    }
}