package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.items.GunItem;
import org.plugin.hardmore.items.sniper.SniperItem;
import org.plugin.hardmore.utility.utility;
























/**
 * Behavior for tamed foxes holding a gun (Sniper, MP7, etc.) to perform ranged attacks (SBL Refactored)
 */
public class FoxGunAttackBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private int attackDelay;
    private int seeTime;

    public FoxGunAttackBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        
        LivingEntity target = this.entity.getTarget();
        if (target == null || !target.isAlive()) return false;

        ItemStack mouthItem = this.entity.getItemBySlot(EquipmentSlot.MAINHAND);
        return mouthItem.getItem() instanceof GunItem;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.entity.getTarget();
        if (target == null || !target.isAlive()) return false;
        
        ItemStack mouthItem = this.entity.getItemBySlot(EquipmentSlot.MAINHAND);
        return mouthItem.getItem() instanceof GunItem;
    }

    @Override
    public void start() {
        this.attackDelay = 0;
        this.seeTime = 0;
    }

    @Override
    public void tick() {
        if (!(this.entity.level() instanceof ServerLevel level)) return;
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        double distSqr = this.entity.distanceToSqr(target);
        boolean canSee = this.entity.getSensing().hasLineOfSight(target);
        
        if (canSee) {
            this.seeTime++;
        } else {
            this.seeTime = 0;
        }

        ItemStack mouthItem = this.entity.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!(mouthItem.getItem() instanceof GunItem gun)) return;

        // Check if owner is in the line of fire
        Player owner = null;
        if (this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) {
            UUID ownerUuid = this.entity.getPersistentData().getUUID("hardmore:owner_uuid");
            owner = level.getPlayerByUUID(ownerUuid);
        }

        boolean blockedByOwner = false;
        if (owner != null && owner.level() == this.entity.level()) {
            blockedByOwner = isOwnerInWay(entity, target, owner);
        }

        // Maintain appropriate distance (approx 10-20 blocks) and avoid owner
        if (blockedByOwner) {
            // If owner is in the way, move sideways to get a clear shot
            Vec3 toTarget = target.position().subtract(this.entity.position()).normalize();
            Vec3 side = new Vec3(-toTarget.z, 0, toTarget.x).scale(3.0);
            
            Vec3 targetPos = this.entity.position().add(side);
            this.entity.getNavigation().moveTo(targetPos.x, targetPos.y, targetPos.z, 1.3D);
        } else if (distSqr > 400.0) {
            this.entity.getNavigation().moveTo(target, 1.3D);
        } else if (!canSee) {
            // If LoS is blocked, find a place where LoS is clear
            tryMoveToLoS(entity, target);
        } else {
            this.entity.getNavigation().stop();
        }

        this.entity.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // Fire only if owner is not in danger
        if (this.seeTime >= 5 && !blockedByOwner) {
            if (this.attackDelay <= 0) {
                // Check if reload is needed
                if (mouthItem.getDamageValue() >= mouthItem.getMaxDamage() - 1) {
                    gun.Reload(mouthItem, level, entity);
                    this.attackDelay = gun.GetReloadTime();
                } else {
                    // Fire
                    gun.Fire(mouthItem, level, entity, 19);
                    
                    // Delay depends on gun type
                    if (gun instanceof SniperItem) {
                        this.attackDelay = utility.random.nextInt(10,60); // Snipers are slower
                    } else {
                        this.attackDelay = 0; // MP7 is high speed
                    }
                }
            }
        }
        
        if (this.attackDelay > 0) {
            this.attackDelay--;
        }
    }

    /**
     * Search for a position with clear Line of Sight to target
     */
    private void tryMoveToLoS(E entity, LivingEntity target) {
        if (this.entity.getNavigation().isInProgress()) return;

        if (this.entity.level() instanceof ServerLevel serverLevel) {
            // Search surrounding ground
            List<BlockPos> candidates = utility.getGround(serverLevel, this.entity.blockPosition(), 2, 8, 3, 8);
            
            // 1. Prioritize positions with LoS and appropriate distance (10-20 blocks)
            for (BlockPos pos : candidates) {
                Vec3 vecPos = Vec3.atBottomCenterOf(pos);
                double dSqr = vecPos.distanceToSqr(target.position());
                if (dSqr >= 100.0 && dSqr <= 400.0) {
                    if (canSeeFrom(entity, vecPos, target)) {
                        this.entity.getNavigation().moveTo(vecPos.x, vecPos.y, vecPos.z, 1.3D);
                        return;
                    }
                }
            }
            
            // 2. Find any position with LoS
            for (BlockPos pos : candidates) {
                Vec3 vecPos = Vec3.atBottomCenterOf(pos);
                if (canSeeFrom(entity, vecPos, target)) {
                    this.entity.getNavigation().moveTo(vecPos.x, vecPos.y, vecPos.z, 1.3D);
                    return;
                }
            }

            // 3. If no clear LoS found, move randomly to "search"
            if (!candidates.isEmpty()) {
                BlockPos randomPos = candidates.get(utility.random.nextInt(candidates.size()));
                this.entity.getNavigation().moveTo(randomPos.getX(), randomPos.getY(), randomPos.getZ(), 1.3D);
            }
        }
    }

    /**
     * Check if target is visible from a specific position
     */
    private boolean canSeeFrom(E entity, Vec3 pos, LivingEntity target) {
        Vec3 start = pos.add(0, this.entity.getEyeHeight(), 0);
        Vec3 end = target.getEyePosition();
        return this.entity.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity)).getType() == HitResult.Type.MISS;
    }

    /**
     * Check if owner is in the line of fire
     */
    private boolean isOwnerInWay(E entity, LivingEntity target, Player owner) {
        Vec3 start = this.entity.getEyePosition();
        Vec3 end = target.getEyePosition();
        Vec3 toTarget = end.subtract(start);
        Vec3 toOwner = owner.getEyePosition().subtract(start);

        double lengthSq = toTarget.lengthSqr();
        if (lengthSq < 0.1) return false;

        // Projection coefficient t onto the fire vector
        double t = toOwner.dot(toTarget) / lengthSq;
        
        // Not in the way if owner is behind the fox (t < 0) or behind the target (t > 1)
        if (t < 0 || t > 1) return false;

        // Shortest distance from fire vector to owner
        Vec3 projection = toTarget.scale(t);
        double distance = toOwner.distanceTo(projection);

        // Obstructing if owner is within 1.5 blocks of fire vector
        return distance < 1.5;
    }
}