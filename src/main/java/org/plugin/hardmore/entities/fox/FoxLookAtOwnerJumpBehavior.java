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
import net.minecraft.world.phys.Vec3;














/**
 * Behavior where the fox jumps slightly while looking at its owner when being looked at nearby (SBL Refactored)
 */
public class FoxLookAtOwnerJumpBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private Player owner;
    private int jumpTimer;
    private static final int COOLDOWN = 100; // 5 second cooldown

    public FoxLookAtOwnerJumpBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        // Random check timing
        if (this.entity.getRandom().nextInt(100) != 0) return false;

        // Must be tamed
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (!this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) return false;
        
        // Conditions for jumping (not sleeping, not sitting, no target, not pouncing, and on ground)
        if (this.entity.isSleeping() || this.entity.isSitting() || this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.getTarget() != null || this.entity.isPouncing() || !this.entity.onGround()) return false;
        
        // Cooldown check
        if (this.entity.getPersistentData().getInt("hardmore:look_jump_cd") > 0) return false;

        UUID uuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
        this.owner = level.getPlayerByUUID(uuid);
        if (this.owner == null || !this.owner.isAlive()) return false;

        // Must be nearby (within 4 blocks)
        if (this.entity.distanceToSqr(this.owner) > 8.0) return false;

        // Check if owner is looking at fox
        return isOwnerLookingAtFox(entity);
    }

    private boolean isOwnerLookingAtFox(E entity) {
        Vec3 ownerLookVec = owner.getViewVector(1.0F);
        Vec3 ownerToFoxVec = this.entity.getEyePosition().subtract(owner.getEyePosition()).normalize();
        double dot = ownerLookVec.dot(ownerToFoxVec);
        // If dot product is >= 0.98, owner is looking almost directly at fox
        return dot > 0.98;
    }

    @Override
    public void start() {
        this.jumpTimer = 20; // Duration (approx 1 second)
        // Set upward vector for a small jump
        Vec3 delta = this.entity.getDeltaMovement();
        this.entity.setDeltaMovement(delta.x, 0.35, delta.z);
        this.entity.getPersistentData().putInt("hardmore:look_jump_cd", COOLDOWN);
    }

    @Override
    public boolean canContinueToUse() {
        return this.jumpTimer > 0;
    }

    @Override
    public void tick() {
        this.jumpTimer--;
        // Keep looking at owner during jump
        if (this.owner != null) {
            this.entity.getLookControl().setLookAt(this.owner, 30.0F, 30.0F);
        }
    }
}