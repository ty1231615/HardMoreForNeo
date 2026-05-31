package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.phys.Vec3;













/**
 * Behavior where the fox sniffs the ground (SBL Refactored)
 */
public class FoxSniffSearchBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private int sniffTime;

    public FoxSniffSearchBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.isSleeping() || this.entity.isSitting()) return false;
        if (this.entity.getTarget() != null) return false;

        return this.entity.getRandom().nextInt(300) == 0;
    }

    @Override
    public void start() {
        this.sniffTime = 40 + this.entity.getRandom().nextInt(40);
        this.entity.getNavigation().stop();
    }

    @Override
    public boolean canContinueToUse() {
        return this.sniffTime > 0 && !this.entity.isSleeping() && !this.entity.isSitting();
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        this.sniffTime--;
        
        Vec3 ground = this.entity.position().add(this.entity.getLookAngle().scale(0.5D)).subtract(0, 0.5D, 0);
        this.entity.getLookControl().setLookAt(ground.x, ground.y, ground.z);

        if (this.sniffTime % 5 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, this.entity.getX(), this.entity.getY(), this.entity.getZ(), 1, 0.1D, 0.1D, 0.1D, 0.01D);
        }
    }

    @Override
    public void stop() {
        super.stop();
    }
}