package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;














/**
 * Behavior for foxes to target the entity that attacked their owner (SBL Refactored)
 */
public class FoxTargetOwnerAttackerBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private LivingEntity ownerAttacker;
    private int lastTimestamp;

    public FoxTargetOwnerAttackerBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (!this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) return false;

        UUID uuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
        Player owner = level.getPlayerByUUID(uuid);

        if (owner == null) return false;

        this.ownerAttacker = owner.getLastHurtByMob();
        if (this.ownerAttacker instanceof Player) return false;
        int i = owner.getLastHurtByMobTimestamp();
        
        // canAttack check might need adjustment depending on how SBL handles targets
        // but for now we'll set the target manually in start if it passes.
        return i != this.lastTimestamp && this.ownerAttacker != null && this.entity.canAttack(this.ownerAttacker);
    }

    @Override
    public void start() {
        ServerLevel level = (ServerLevel) this.entity.level();
        this.entity.setTarget(this.ownerAttacker);
        UUID uuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
        Player owner = level.getPlayerByUUID(uuid);
        if (owner != null) {
            this.lastTimestamp = owner.getLastHurtByMobTimestamp();
        }
    }
}