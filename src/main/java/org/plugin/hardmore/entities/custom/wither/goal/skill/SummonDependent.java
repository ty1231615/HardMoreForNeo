package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.goals.simpleAction.ForcusTargetBehavior;
import org.plugin.hardmore.utility.utility;

import java.util.List;
import java.util.function.Supplier;

public class SummonDependent<mob extends Mob> extends RangedSkill {

    public Supplier<mob> entitySupplier;
    private final boolean removal;
    private final String reason;

    public SummonDependent(Mob entity, double activeRange, double probability, int activeTime, int additionCooltime, Supplier<mob> entitySupplier, Boolean removal) {
        this(entity, activeRange, probability, activeTime, additionCooltime, entitySupplier, removal, "MOB_SUMMONED");
    }

    public SummonDependent(Mob entity, double activeRange, double probability, int activeTime, int additionCooltime, Supplier<mob> entitySupplier, Boolean removal, String reason) {
        super(entity, activeRange, probability, activeTime, additionCooltime);
        this.entitySupplier = entitySupplier;
        this.removal = removal;
        this.reason = reason;
    }

    @Override
    public double GetProbability() {
        // レベルに応じて召喚数が増えるため、ベースの確率を少しずつ下げる
        // レベル150（+1体）ごとに元の確率の 0.8倍 に減衰させる（指数関数的減衰）
        double reductionFactor = Math.pow(0.8, (double) this.getLevel() / 150.0);
        return super.GetProbability() * reductionFactor;
    }

    @Override
    public boolean canUse() {
        return super.canUse() && InSight(self.getTarget());
    }

    @Override
    public void start() {
        super.start();

        ServerLevel world = (ServerLevel) self.level();

        int summonCount = 1 + (this.getLevel() / 150); // レベル150ごとに1体追加

        for (int i = 0; i < summonCount; i++) {
            List<BlockPos> spawnPositions = utility.getGround(world, self.getOnPos(), (int) (self.getEyeHeight()+0.1), 10, 10, 1, 10, 10, 10);

            BlockPos spawnPosition;
            if (spawnPositions.isEmpty()) {
                spawnPosition = self.blockPosition();
            } else {
                spawnPosition = spawnPositions.get(world.random.nextInt(spawnPositions.size()));
            }

            mob entity = entitySupplier.get();
            entity.setPos(spawnPosition.getCenter().x, spawnPosition.getCenter().y, spawnPosition.getCenter().z);

            entity.goalSelector.addGoal(1, new ForcusTargetBehavior<>(entity, self.getTarget(), removal));

            entity.addTag(this.reason);

            world.addFreshEntity(entity);
        }

        world.playSound(
                null,
                self.getX(),
                self.getY(),
                self.getZ(),
                SoundEvents.EVOKER_PREPARE_SUMMON,
                self.getSoundSource(),
                1.5F,
                1.3F
        );
    }
}
