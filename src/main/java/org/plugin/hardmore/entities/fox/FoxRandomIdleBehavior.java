package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import org.plugin.hardmore.mixins.FoxAccessor;















/**
 * Behavior for tamed foxes to randomly sit or sleep when near their owner (SBL Refactored)
 */
public class FoxRandomIdleBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private Player owner;
    private int idleTime;
    private int actionType;
    private float lockedYRot;
    private float lockedXRot;

    public FoxRandomIdleBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (!this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.isSleeping() || this.entity.isSitting()) return false;
        if (this.entity.getTarget() != null) return false;

        UUID uuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
        this.owner = level.getPlayerByUUID(uuid);
        if (this.owner == null || !this.owner.isAlive()) return false;

        float range = this.entity.getPersistentData().getFloat("hardmore:action_range");
        if (range <= 0) range = 6.0F;
        double maxDistSqr = (range * 0.5) * (range * 0.5); // Random action within half the action range
        
        if (this.entity.distanceToSqr(this.owner) > maxDistSqr) return false;
        if (this.entity.getRandom().nextInt(600) != 0) return false;

        return true;
    }

    @Override
    public void start() {
        this.lockedYRot = this.entity.getYRot();
        this.lockedXRot = this.entity.getXRot();
        this.actionType = this.entity.getRandom().nextInt(3);
        this.idleTime = 200 + this.entity.getRandom().nextInt(400);
        this.entity.getNavigation().stop();
        applyAction(entity, true);
    }

    private void applyAction(E entity, boolean start) {
        FoxAccessor accessor = (FoxAccessor) entity;
        switch (this.actionType) {
            case 0: case 2:
                accessor.invokeSetSitting(start);
                accessor.invokeSetSleeping(false);
                break;
            case 1:
                accessor.invokeSetSitting(false);
                accessor.invokeSetSleeping(start);
                break;
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (this.idleTime <= 0) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.getTarget() != null || this.entity.getLastHurtByMob() != null) return false;
        
        if (this.owner == null || !this.owner.isAlive()) return false;
        
        float range = this.entity.getPersistentData().getFloat("hardmore:action_range");
        if (range <= 0) range = 6.0F;
        double maxDistSqr = range * range; // OK as long as within action range

        if (this.entity.distanceToSqr(this.owner) > maxDistSqr) return false;

        return true;
    }

    @Override
    public void tick() {
        this.idleTime--;
        FoxAccessor accessor = (FoxAccessor) entity;

        if (this.actionType == 0) {
            accessor.invokeSetSitting(true);
            accessor.invokeSetSleeping(false);
            this.entity.getLookControl().setLookAt(this.owner, 10.0F, (float)this.entity.getMaxHeadXRot());
        } else if (this.actionType == 1) {
            accessor.invokeSetSitting(false);
            accessor.invokeSetSleeping(true);
            this.entity.setYRot(this.lockedYRot);
            this.entity.setXRot(this.lockedXRot);
            this.entity.setYHeadRot(this.lockedYRot);
            this.entity.setYBodyRot(this.lockedYRot);
        } else if (this.actionType == 2) {
            accessor.invokeSetSitting(true);
            accessor.invokeSetSleeping(false);
        }
        this.entity.getNavigation().stop();
    }

    @Override
    public void stop() {
        applyAction(entity, false);
        this.owner = null;
    }
}