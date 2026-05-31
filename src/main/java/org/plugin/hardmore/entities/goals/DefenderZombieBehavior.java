package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.items.GunItem;


















/**
 * DefenderZombieBehavior: ｿｼｲｲｮｳｹｮｋ≧ｫｋ (SBL Refactored)
 */
public class DefenderZombieBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private LivingEntity protectTarget;
    private int pathingDelay;

    public DefenderZombieBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        return this.entity.getTags().contains("hardmore_zombie_role_defender") &&
               (this.entity.getTarget() != null || this.entity.getTarget() != null);
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        LivingEntity enemy = this.entity.getTarget();
        if (enemy == null) return;

        // ｋｹｹｮ↓｢
        if (--this.pathingDelay <= 0) {
            this.pathingDelay = 20;
            this.protectTarget = findAllyToProtect(level, entity);
        }

        double distSqr = this.entity.distanceToSqr(enemy);
        boolean shouldShield = distSqr < 144.0 || isEnemyRanged(enemy);

        if (this.protectTarget != null && this.protectTarget.isAlive()) {
            // ｳｹｨｵｮ↓ｲｾｼｽｮｨｮｼｹｮ2Οｵｊ
            Vec3 allyPos = this.protectTarget.position();
            Vec3 enemyPos = enemy.position();
            Vec3 directionToEnemy = enemyPos.subtract(allyPos).normalize();
            Vec3 defendPos = allyPos.add(directionToEnemy.scale(2.0));
            
            // ｲｾｼｿｽｮｸｻ
            this.entity.getNavigation().moveTo(defendPos.x, defendPos.y, defendPos.z, 1.2);
            this.entity.getLookControl().setLookAt(enemy, 30.0F, 30.0F);
        } else {
            // ｋｹｹ＞ｪｴｵｫ▼
            if (distSqr > 4.0) {
                this.entity.getNavigation().moveTo(enemy, 1.0);
            }
            this.entity.getLookControl().setLookAt(enemy, 30.0F, 30.0F);
        }

        // ｾｧ∴°ｩ°ｮ､
        if (shouldShield) {
            if (!this.entity.isUsingItem()) {
                this.entity.startUsingItem(InteractionHand.OFF_HAND);
            }
        } else {
            this.entity.stopUsingItem();
        }
    }

    private LivingEntity findAllyToProtect(ServerLevel level, E entity) {
        // ㍾√↑ｳｹ､ｴ｢
        List<Mob> allies = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(10.0), 
            e -> e instanceof Enemy && e != entity && (
                e.getTags().contains("hardmore_zombie_role_healer") ||
                e.getTags().contains("hardmore_zombie_role_commander") ||
                e.getTags().contains("hardmore_zombie_role_crafter")
            ));
        
        if (allies.isEmpty()) return null;
        
        // ｿ￥ｮｦ√↑ｳｹｿ☆
        allies.sort((a, b) -> Double.compare(this.entity.distanceToSqr(a), this.entity.distanceToSqr(b)));
        return allies.get(0);
    }

    private boolean isEnemyRanged(LivingEntity enemy) {
        // ｩｮｦｨ
        if (enemy.getMainHandItem().getItem() instanceof ProjectileWeaponItem || 
            enemy.getOffhandItem().getItem() instanceof ProjectileWeaponItem) {
            return true;
        }
        // Modｮ
        return enemy.getMainHandItem().getItem() instanceof GunItem;
    }

    @Override
    public void stop() {
        this.entity.stopUsingItem();
        this.protectTarget = null;
    }
}