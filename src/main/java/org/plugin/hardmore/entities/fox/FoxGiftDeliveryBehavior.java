package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;















/**
 * Behavior for foxes to deliver items in their mouth to their owner (SBL Refactored)
 */
public class FoxGiftDeliveryBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private Player owner;
    private int timeout;

    public FoxGiftDeliveryBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (!this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.getPersistentData().getInt("hardmore:gift_cooldown") > 0) return false;
        if (this.entity.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) return false;
        
        // Do not deliver if holding an item that was manually given
        if (this.entity.getPersistentData().getBoolean("hardmore:manual_item")) return false;

        UUID uuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
        this.owner = level.getPlayerByUUID(uuid);
        return this.owner != null && this.owner.isAlive();
    }

    @Override
    public void start() {
        this.timeout = 200; // Give up after 10 seconds
        this.entity.getNavigation().moveTo(this.owner, 1.2D);
    }

    @Override
    public boolean canContinueToUse() {
        return this.timeout > 0 && this.owner != null && this.owner.isAlive() && !this.entity.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty();
    }

    @Override
    public void tick() {
        this.timeout--;
        double distSqr = this.entity.distanceToSqr(this.owner);
        if (distSqr > 4.0) {
            if (this.timeout % 20 == 0) {
                this.entity.getNavigation().moveTo(this.owner, 1.2D);
            }
        } else {
            ItemStack mouthItem = this.entity.getItemBySlot(EquipmentSlot.MAINHAND);
            if (!mouthItem.isEmpty()) {
                this.entity.setCanPickUpLoot(false);
                this.entity.getPersistentData().putInt("hardmore:no_pickup_timer", 100);
                this.entity.spawnAtLocation(mouthItem.copy());
                mouthItem.setCount(0);
                this.entity.getNavigation().stop();
                this.entity.setIsPouncing(true);
                this.entity.getPersistentData().putInt("hardmore:gift_cooldown", 600);
                this.timeout = 0;
            }
        }
    }

    @Override
    public void stop() {
        this.entity.setIsPouncing(false);
        this.owner = null;
    }
}