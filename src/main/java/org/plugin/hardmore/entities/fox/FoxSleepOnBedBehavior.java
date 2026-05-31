package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import org.plugin.hardmore.mixins.FoxAccessor;















/**
 * Behavior for foxes to sleep on a nearby bed (SBL Refactored)
 */
public class FoxSleepOnBedBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private BlockPos targetPos;
    private int tryTicks;
    private final double speed;
    private final int range;

    public FoxSleepOnBedBehavior(E entity, double speed, int range) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
this.speed = speed;
        this.range = range;
    }

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.getTarget() != null || this.entity.getLastHurtByMob() != null) return false;
        if (this.entity.isSleeping()) return false;

        this.targetPos = findNearestBed(level, entity);
        return this.targetPos != null;
    }

    @Override
    public void start() {
        this.tryTicks = 0;
        this.entity.getNavigation().moveTo(this.targetPos.getX() + 0.5, this.targetPos.getY(), this.targetPos.getZ() + 0.5, this.speed);
    }

    @Override
    public void tick() {
        this.tryTicks++;
        if (this.entity.distanceToSqr(this.targetPos.getX() + 0.5, this.targetPos.getY(), this.targetPos.getZ() + 0.5) < 1.5) {
            FoxAccessor accessor = (FoxAccessor) entity;
            if (!this.entity.isSleeping()) {
                accessor.invokeSetSitting(false);
                accessor.invokeSetSleeping(true);
            }
            this.entity.getNavigation().stop();
        } else {
            if (this.tryTicks % 40 == 0) {
                this.entity.getNavigation().moveTo(this.targetPos.getX() + 0.5, this.targetPos.getY(), this.targetPos.getZ() + 0.5, this.speed);
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return this.targetPos != null && !this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && this.entity.getTarget() == null && this.entity.getLastHurtByMob() == null;
    }

    @Override
    public void stop() {
        FoxAccessor accessor = (FoxAccessor) entity;
        accessor.invokeSetSleeping(false);
        this.targetPos = null;
    }

    private BlockPos findNearestBed(ServerLevel level, E entity) {
        BlockPos pos = this.entity.blockPosition();
        for (BlockPos blockpos : BlockPos.betweenClosed(pos.offset(-range, -4, -range), pos.offset(range, 4, range))) {
            if (level.getBlockState(blockpos).is(BlockTags.BEDS) && level.isEmptyBlock(blockpos.above())) {
                return blockpos.immutable();
            }
        }
        return null;
    }
}