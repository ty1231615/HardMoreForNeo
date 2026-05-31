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













/**
 * Behavior for foxes to chase their own tail and spin around near the owner (SBL Refactored)
 */
public class FoxTailChaseBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private int timer;
    private Player owner;

    public FoxTailChaseBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (!this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) return false;
        if (this.entity.isSleeping() || this.entity.isSitting() || this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.getTarget() != null) return false;

        UUID uuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
        this.owner = level.getPlayerByUUID(uuid);
        if (this.owner == null || !this.owner.isAlive()) return false;

        if (this.entity.distanceToSqr(this.owner) > 25.0) return false;
        
        return this.entity.getRandom().nextInt(400) == 0;
    }

    @Override
    public void start() {
        this.timer = 40 + this.entity.getRandom().nextInt(40);
        this.entity.getPersistentData().putBoolean("hardmore:is_chasing_tail", true);
        this.entity.getNavigation().stop();
    }

    @Override
    public void tick() {
        this.timer--;
        float yRot = this.entity.getYRot() + 20.0F;
        this.entity.setYRot(yRot);
        this.entity.setYHeadRot(yRot);
        this.entity.setYBodyRot(yRot);
        
        this.entity.getNavigation().moveTo(
            this.entity.getX() + Math.cos(Math.toRadians(yRot)) * 0.1,
            this.entity.getY(),
            this.entity.getZ() + Math.sin(Math.toRadians(yRot)) * 0.1,
            1.0D
        );
    }

    @Override
    public boolean canContinueToUse() {
        return this.timer > 0 && this.owner != null && this.owner.isAlive() && !this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit");
    }

    @Override
    public void stop() {
        this.entity.getPersistentData().putBoolean("hardmore:is_chasing_tail", false);
        this.entity.getNavigation().stop();
    }
}