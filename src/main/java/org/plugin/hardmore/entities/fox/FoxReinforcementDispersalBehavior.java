package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.phys.Vec3;














/**
 * Behavior for reinforcement foxes to disperse and eventually disappear after their target is defeated (SBL Refactored)
 */
public class FoxReinforcementDispersalBehavior<E extends Fox> extends Goal {
    protected final E entity;

    public FoxReinforcementDispersalBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_reinforcement")) return false;
        
        LivingEntity target = this.entity.getTarget();
        return target == null || !target.isAlive();
    }

    @Override
    public void start() {
        moveToRandomPos(entity);
    }

    @Override
    public void tick() {
        if (this.entity.getNavigation().isDone()) {
            moveToRandomPos(entity);
        }
        
        int timer = this.entity.getPersistentData().getInt("hardmore:reinforcement_timer");
        if (timer > 0) {
            this.entity.getPersistentData().putInt("hardmore:reinforcement_timer", timer - 5);
        }
    }

    @Override
    public void stop() {
        ServerLevel level = (ServerLevel) this.entity.level();
    }

    private void moveToRandomPos(E entity) {
        Vec3 randomPos = DefaultRandomPos.getPos(entity, 15, 7);
        if (randomPos != null) {
            this.entity.getNavigation().moveTo(randomPos.x, randomPos.y, randomPos.z, 1.5D);
        }
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.entity.getTarget();
        return (target == null || !target.isAlive()) && this.entity.getPersistentData().getBoolean("hardmore:is_reinforcement");
    }
}