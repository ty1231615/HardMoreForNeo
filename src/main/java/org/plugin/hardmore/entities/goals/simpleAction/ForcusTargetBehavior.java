package org.plugin.hardmore.entities.goals.simpleAction;

import java.util.EnumSet;
import java.util.Objects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * ForcusTargetBehavior: Focus on a specific target (Converted to Goal)
 */
public class ForcusTargetBehavior<E extends Mob> extends Goal {
    protected final E entity;
    public LivingEntity target;
    public Boolean removal;

    public ForcusTargetBehavior(E entity, LivingEntity target, Boolean removal) {
        this.entity = entity;
        this.target = target;
        this.removal = removal;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        boolean result = Objects.nonNull(this.target) && this.target.isAlive();
        if (removal && !result) {
            this.entity.remove(Entity.RemovalReason.KILLED);
        }
        return result && this.entity.getTarget() != this.target;
    }

    @Override
    public void start() {
        this.entity.setTarget(this.target);
    }
    
    @Override
    public boolean canContinueToUse() {
        return false;
    }
}
