package org.plugin.hardmore.entities.bossEntity.goal;

import java.util.ArrayList;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/**
 * RandomTargetBehavior: Goal that periodically sets a random player as the target
 */
public class RandomTargetBehavior<E extends Mob> extends Goal {
    protected final E entity;
    public int chance;
    private final ArrayList<LivingEntity> targets = new ArrayList<>();

    public RandomTargetBehavior(E entity, int chance) {
        this.entity = entity;
        this.chance = chance;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.entity.level().getRandom().nextInt(0, chance) == 0;
    }

    @Override
    public void start() {
        ServerLevel level = (ServerLevel) this.entity.level();
        this.updateTargets(level, this.entity);
        if (this.targets.isEmpty()) {
            return;
        }
        int index = this.targets.size() > 1 ? this.entity.level().getRandom().nextInt(this.targets.size()) : 0;
        this.entity.setTarget(this.targets.get(index));
    }

    protected void updateTargets(ServerLevel level, E entity) {
        for (Player player : level.players()) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator()) {
                this.addTarget(player);
            }
        }
        targets.removeIf(target -> !target.isAlive() || (target instanceof Player p && (p.isCreative() || p.isSpectator())));
    }

    public void addTarget(LivingEntity entity) {
        if (!targets.contains(entity)) {
            targets.add(entity);
        }
    }
}
