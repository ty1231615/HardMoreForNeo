package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

public class FoxFollowOwnerBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private LivingEntity owner;
    private final double speedModifier;
    private int updateCountdownTicks;
    private final float stopDistance;
    private final float startDistance;
    private float oldWaterCost;

    public FoxFollowOwnerBehavior(E entity, double speedModifier, float startDistance, float stopDistance) {
        this.entity = entity;
        this.speedModifier = speedModifier;
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    private float getDynamicStartDistance(E entity) {
        if (this.entity.getPersistentData().contains("hardmore:action_range")) {
            return this.entity.getPersistentData().getFloat("hardmore:action_range");
        }
        return this.startDistance;
    }

    @Override
    public boolean canUse() {
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) {
            return false;
        }
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) {
            return false;
        }
        if (!this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) {
            return false;
        }
        UUID uuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
        Player player = this.entity.level().getPlayerByUUID(uuid);
        if (player == null || player.isSpectator()) {
            return false;
        }
        
        float dynamicStartDist = getDynamicStartDistance(entity);
        if (this.entity.distanceToSqr(player) < (double)(dynamicStartDist * dynamicStartDist)) {
            return false;
        }
        this.owner = player;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) {
            return false;
        }
        if (this.owner == null || !this.owner.isAlive() || this.entity.level() != this.owner.level()) {
            return false;
        }
        return !(this.entity.distanceToSqr(this.owner) <= (double)(this.stopDistance * this.stopDistance));
    }

    @Override
    public void start() {
        this.updateCountdownTicks = 0;
        this.oldWaterCost = this.entity.getPathfindingMalus(PathType.WATER);
        this.entity.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    @Override
    public void stop() {
        this.owner = null;
        this.entity.getNavigation().stop();
        this.entity.setPathfindingMalus(PathType.WATER, this.oldWaterCost);
    }

    @Override
    public void tick() {
        if (this.owner == null) return;
        
        this.entity.getLookControl().setLookAt(this.owner, 10.0F, (float)this.entity.getMaxHeadXRot());
        if (--this.updateCountdownTicks <= 0) {
            this.updateCountdownTicks = 20;
            if (!this.entity.isLeashed() && !this.entity.isPassenger()) {
                float dynamicStartDist = getDynamicStartDistance(entity);
                double teleportDistSqr = Math.max(144.0D, (double)((dynamicStartDist + 10.0F) * (dynamicStartDist + 10.0F)));
                
                if (this.entity.level() != this.owner.level() || this.entity.distanceToSqr(this.owner) >= teleportDistSqr) {
                    this.teleportToOwner(entity);
                } else {
                    this.entity.getNavigation().moveTo(this.owner, this.speedModifier);
                }
            }
        }
    }

    private void teleportToOwner(E entity) {
        BlockPos blockpos = this.owner.blockPosition();

        for(int i = 0; i < 10; ++i) {
            int j = this.randomIntInclusive(entity, -3, 3);
            int k = this.randomIntInclusive(entity, -1, 1);
            int l = this.randomIntInclusive(entity, -3, 3);
            if (this.maybeTeleportTo(entity, blockpos.getX() + j, blockpos.getY() + k, blockpos.getZ() + l)) {
                return;
            }
        }
    }

    private boolean maybeTeleportTo(E entity, int x, int y, int z) {
        if (Math.abs((double)x - this.owner.getX()) < 2.0D && Math.abs((double)z - this.owner.getZ()) < 2.0D) {
            return false;
        } else if (!this.canTeleportTo(entity, new BlockPos(x, y, z))) {
            return false;
        } else {
            this.entity.teleportTo((double)x + 0.5D, (double)y, (double)z + 0.5D);
            this.entity.getNavigation().stop();
            return true;
        }
    }

    private boolean canTeleportTo(E entity, BlockPos pos) {
        PathType pathtype = WalkNodeEvaluator.getPathTypeStatic(entity, pos.mutable());
        if (pathtype != PathType.WALKABLE) {
            return false;
        } else {
            BlockState blockstate = this.entity.level().getBlockState(pos.below());
            if (blockstate.isAir()) {
                return false;
            } else {
                BlockPos blockpos = pos.subtract(this.entity.blockPosition());
                return this.entity.level().noCollision(entity, this.entity.getBoundingBox().move(blockpos));
            }
        }
    }

    private int randomIntInclusive(E entity, int min, int max) {
        return this.entity.getRandom().nextInt(max - min + 1) + min;
    }
}
