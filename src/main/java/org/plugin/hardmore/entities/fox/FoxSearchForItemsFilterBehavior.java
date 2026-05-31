package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.item.ItemEntity;
import org.plugin.hardmore.mixins.FoxAccessor;















/**
 * Behavior for foxes to search and pick up nearby items, while filtering out items dropped by players (SBL Refactored)
 */
public class FoxSearchForItemsFilterBehavior<E extends Fox> extends Goal {
    protected final E entity;

    public FoxSearchForItemsFilterBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (!this.entity.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) return false;
        if (this.entity.getTarget() != null || this.entity.getLastHurtByMob() != null) return false;
        if (!this.entity.canPickUpLoot()) return false;
        if (this.entity.getRandom().nextInt(10) != 0) return false;
        
        return !getTargetItems(level, entity).isEmpty();
    }

    @Override
    public void start() {
        ServerLevel level = (ServerLevel) this.entity.level();
        List<ItemEntity> list = getTargetItems(level, entity);
        if (!list.isEmpty()) {
            this.entity.getNavigation().moveTo(list.get(0), 1.2D);
        }
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (!this.entity.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) return;

        List<ItemEntity> list = getTargetItems(level, entity);
        if (!list.isEmpty()) {
            ItemEntity targetItem = list.get(0);
            this.entity.getNavigation().moveTo(targetItem, 1.2D);
            if (this.entity.distanceToSqr(targetItem) < 2.0) {
                ((FoxAccessor) entity).invokeOnItemPickup(targetItem);
            }
        }
    }

    @Override
    public void stop() {
        ServerLevel level = (ServerLevel) this.entity.level();
        super.stop();
    }

    private List<ItemEntity> getTargetItems(ServerLevel level, E entity) {
        return level.getEntitiesOfClass(ItemEntity.class, this.entity.getBoundingBox().inflate(8.0D, 8.0D, 8.0D), (item) -> {
            if (item.hasPickUpDelay() || !item.isAlive()) return false;
            if (this.entity.getPersistentData().getBoolean("hardmore:is_tamed") && item.getPersistentData().getBoolean("hardmore:player_dropped")) {
                return false;
            }
            return ((FoxAccessor) entity).invokeCanHoldItem(item.getItem());
        });
    }
}