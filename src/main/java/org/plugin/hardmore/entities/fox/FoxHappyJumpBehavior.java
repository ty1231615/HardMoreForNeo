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
 * Behavior for jumping happily near the owner (SBL Refactored)
 */
public class FoxHappyJumpBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private int timer;

    public FoxHappyJumpBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (!this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) return false;
        if (this.entity.isSleeping() || this.entity.isSitting() || this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.getPersistentData().getInt("hardmore:happy_jump_cd") > 0) return false;

        UUID uuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
        Player owner = level.getPlayerByUUID(uuid);

        return owner != null && owner.isAlive() && this.entity.distanceToSqr(owner) < 16.0 && this.entity.getRandom().nextInt(100) == 0;
    }

    @Override
    public void start() {
        this.timer = 20; // 1 second action
        this.entity.setIsPouncing(true);
        this.entity.getPersistentData().putInt("hardmore:happy_jump_cd", 400 + this.entity.getRandom().nextInt(400));
    }

    @Override
    public boolean canContinueToUse() {
        return this.timer > 0;
    }

    @Override
    public void tick() {
        this.timer--;
    }

    @Override
    public void stop() {
        this.entity.setIsPouncing(false);
    }
}