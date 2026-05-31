package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;















/**
 * Behavior for foxes leaving the owner (SBL Refactored)
 */
public class FoxLeaveBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private final double speed;
    private double targetX;
    private double targetZ;
    private Player owner;
    private int farewellState = 0; // 0: Looking, 1: Preparing Jump 1, 2: Waiting Jump 1 landing, 3: Preparing Jump 2, 4: Waiting Jump 2 landing, 5: Moving
    private int farewellTimer = 0;

    public FoxLeaveBehavior(E entity, double speed) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
this.speed = speed;
    }

    @Override
    public boolean canUse() {
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_leaving")) {
            return false;
        }
        this.targetX = this.entity.getPersistentData().getDouble("hardmore:leave_x");
        this.targetZ = this.entity.getPersistentData().getDouble("hardmore:leave_z");
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.entity.getPersistentData().getBoolean("hardmore:is_leaving");
    }

    @Override
    public void start() {
        ServerLevel level = (ServerLevel) this.entity.level();
        this.farewellState = 0;
        this.farewellTimer = 40; // Look for 2 seconds
        
        if (this.entity.getPersistentData().hasUUID("hardmore:last_owner_uuid")) {
            UUID uuid = this.entity.getPersistentData().getUUID("hardmore:last_owner_uuid");
            this.owner = level.getPlayerByUUID(uuid);
        }

        if (this.owner == null) {
            this.farewellState = 5; // Leave immediately if owner not found
            this.moveToNextWaypoint(entity);
        }
    }

    @Override
    public void tick() {
        if (farewellState < 5) {
            handleFarewell(entity);
        } else {
            if (this.entity.getNavigation().isDone() || this.entity.getRandom().nextInt(20) == 0) {
                this.moveToNextWaypoint(entity);
            }
        }
    }

    private void handleFarewell(E entity) {
        if (this.owner != null) {
            this.entity.getLookControl().setLookAt(this.owner, 30.0F, 30.0F);
        }
        this.entity.getNavigation().stop();

        switch (farewellState) {
            case 0: // Looking
                if (--farewellTimer <= 0) {
                    farewellState = 1;
                    farewellTimer = 10;
                }
                break;
            case 1: // Preparing Jump 1
                if (--farewellTimer <= 0) {
                    this.entity.getJumpControl().jump();
                    this.entity.setIsPouncing(true);
                    farewellState = 2;
                }
                break;
            case 2: // Waiting Jump 1 landing
                if (this.entity.onGround()) {
                    this.entity.setIsPouncing(false);
                    farewellState = 3;
                    farewellTimer = 10;
                }
                break;
            case 3: // Preparing Jump 2
                if (--farewellTimer <= 0) {
                    this.entity.getJumpControl().jump();
                    this.entity.setIsPouncing(true);
                    farewellState = 4;
                }
                break;
            case 4: // Waiting Jump 2 landing
                if (this.entity.onGround()) {
                    this.entity.setIsPouncing(false);
                    farewellState = 5; // Transition to moving
                    this.moveToNextWaypoint(entity);
                }
                break;
        }
    }

    private void moveToNextWaypoint(E entity) {
        Vec3 targetVec = new Vec3(this.targetX, this.entity.getY(), this.targetZ);
        // Find a waypoint towards the target (approx 16 blocks away)
        Vec3 waypoint = DefaultRandomPos.getPosTowards(entity, 16, 7, targetVec, (float)Math.PI / 2);
        
        if (waypoint != null) {
            this.entity.getNavigation().moveTo(waypoint.x, waypoint.y, waypoint.z, this.speed);
        } else {
            // If no waypoint found, move directly towards target a bit
            Vec3 dir = targetVec.subtract(this.entity.position()).normalize().scale(8.0);
            this.entity.getNavigation().moveTo(this.entity.getX() + dir.x, this.entity.getY(), this.entity.getZ() + dir.z, this.speed);
        }
    }

    @Override
    public void stop() {
        this.owner = null;
    }
}