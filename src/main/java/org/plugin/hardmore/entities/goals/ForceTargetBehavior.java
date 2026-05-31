package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;












/**
 * ForceTargetBehavior: ｮ＆◆ｿｼｲ↓＞¢◆√ (SBL Refactored)
 */
public class ForceTargetBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private final LivingEntity forcedTarget;

    public ForceTargetBehavior(E entity, LivingEntity target) {
        this.entity = entity;
        this.forcedTarget = target;
    }

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        return this.forcedTarget != null && this.forcedTarget.isAlive() && this.entity.isAlive() && this.entity.level() == this.forcedTarget.level();
    }

    @Override
    public void start() {
        this.entity.setTarget(this.forcedTarget);
    }

    @Override
    public void tick() {
        if (this.entity.getTarget() != this.forcedTarget) {
            this.entity.setTarget(this.forcedTarget);
        }
    }

    @Override
    public boolean canContinueToUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        return this.forcedTarget != null && this.forcedTarget.isAlive() && this.entity.isAlive() && this.entity.level() == this.forcedTarget.level();
    }
}