package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;

/**
 * ZombieGroupBehavior: AI for Zombie Grouping (Converted to Goal)
 */
public class ZombieGroupBehavior<E extends Zombie> extends Goal {
    protected final E entity;
    private Zombie leader;
    private int checkDelay;

    public ZombieGroupBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() != null) return false;
        
        if (--this.checkDelay <= 0) {
            this.checkDelay = 40 + this.entity.getRandom().nextInt(40);
            findLeader((ServerLevel) this.entity.level(), this.entity);
        }
        
        return this.leader != null && this.leader.isAlive() && this.entity.distanceToSqr(this.leader) > 25.0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.leader != null && this.leader.isAlive() && this.entity.getTarget() == null && this.entity.distanceToSqr(this.leader) > 9.0;
    }

    @Override
    public void tick() {
        if (this.leader != null) {
            this.entity.getNavigation().moveTo(this.leader, 1.0);
            
            LivingEntity leaderTarget = this.leader.getTarget();
            if (leaderTarget != null) {
                this.entity.setTarget(leaderTarget);
            }
        }
    }

    @Override
    public void stop() {
        this.leader = null;
    }

    private void findLeader(ServerLevel level, E entity) {
        if (isPotentialLeader(entity)) {
            this.leader = null;
            return;
        }

        List<Zombie> nearby = level.getEntitiesOfClass(Zombie.class, this.entity.getBoundingBox().inflate(15.0), 
            z -> z != entity && isPotentialLeader(z));
        
        if (!nearby.isEmpty()) {
            Zombie best = null;
            int maxPriority = -1;
            for (Zombie z : nearby) {
                int p = getLeaderPriority(z);
                if (p > maxPriority) {
                    maxPriority = p;
                    best = z;
                }
            }
            this.leader = best;
        } else {
            List<Zombie> anyZombies = level.getEntitiesOfClass(Zombie.class, this.entity.getBoundingBox().inflate(10.0), 
                z -> z != entity && z.isAlive());
            if (!anyZombies.isEmpty()) {
                this.leader = anyZombies.get(0);
            }
        }
    }

    private int getLeaderPriority(Zombie z) {
        if (z.getTags().contains("hardmore_zombie_role_swordmaster")) return 100;
        if (z.getTags().contains("hardmore_zombie_role_commander")) return 50;
        if (z.getTags().contains("hardmore_zombie_role_architect")) return 30;
        if (z.getTags().contains("hardmore_zombie_role_crafter")) return 20;
        if (z.getTags().contains("hardmore_zombie_role_healer")) return 20;
        if (z.getTags().contains("hardmore_strengthened")) return 10;
        return 0;
    }

    private boolean isPotentialLeader(Zombie z) {
        return getLeaderPriority(z) > 0;
    }
}
