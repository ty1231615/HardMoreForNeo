package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.state.BlockState;















public class BreacherCreeperBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private BlockPos targetBlock;

    public BreacherCreeperBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (this.entity.getTarget() == null) return false;
        if (!this.entity.getTags().contains("hardmore_creeper_role_breacher")) return false;
        LivingEntity target = this.entity.getTarget();
        if (target == null || !target.isAlive()) return false;

        BlockPos selfPos = this.entity.blockPosition();
        BlockPos forward = selfPos.relative(this.entity.getDirection());
        
        if (isSolid(level, entity, forward) || isSolid(level, entity, forward.above())) {
            this.targetBlock = isSolid(level, entity, forward.above()) ? forward.above() : forward;
            return true;
        }
        
        return false;
    }

    private boolean isSolid(ServerLevel level, E entity, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0;
    }

    @Override
    public void tick() {
        if (this.targetBlock == null) return;

        double distSqr = this.entity.distanceToSqr(targetBlock.getX() + 0.5, targetBlock.getY(), targetBlock.getZ() + 0.5);
        if (distSqr > 4.0) {
            this.entity.getNavigation().moveTo(targetBlock.getX(), targetBlock.getY(), targetBlock.getZ(), 1.2);
        } else {
            this.entity.getNavigation().stop();
            if (entity instanceof Creeper creeper) {
                creeper.setSwellDir(1);
            }
        }
    }
}