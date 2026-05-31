package org.plugin.hardmore.entities.goals.skills.other;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.utility.utility;

import java.util.List;

public class RotateAnyGrounds extends RangedSkill {

    public int rangeX;
    public int rangeY;
    public int rangeZ;
    public double speed;
    public int accuracy;
    public int maxTaskTime;
    public Progress task;
    public BlockPos targetPos;
    private Path path;

    public RotateAnyGrounds(Mob entity, double activeRange, double probability, int activeTime, int additionCooltime, int accuracy, double speed, int maxTasktime, int rangeX, int rangeY, int rangeZ) {
        super(entity, activeRange, probability, activeTime, additionCooltime);
        this.rangeX = rangeX;
        this.rangeY = rangeY;
        this.rangeZ = rangeZ;
        this.speed = speed;
        this.accuracy = accuracy;
        this.maxTaskTime = maxTasktime;
        this.task = new Progress(0, maxTasktime, 1);
    }

    @Override
    public boolean init() {
        ServerLevel world = (ServerLevel) self.level();

        int entityHeight = (int) Math.ceil(self.getBbHeight());
        List<BlockPos> grounds = utility.getGround(world, self.getTarget().blockPosition(), entityHeight, rangeX, rangeY, rangeZ);

        if (grounds.isEmpty()) {
            return false; // No valid ground positions found
        }

        this.targetPos = grounds.get(world.random.nextInt(grounds.size()));

        this.task.reset();

        self.getNavigation().stop();
        this.ticking = true;

        return true;
    }

    public void selectTargetPos() {
        ServerLevel world = (ServerLevel) self.level();
        LivingEntity target = self.getTarget();
        if (target == null) return;

        int entityHeight = (int) Math.ceil(self.getBbHeight());
        List<BlockPos> grounds = utility.getGround(world, target.blockPosition(), entityHeight, rangeX, rangeY, rangeZ);

        if (!grounds.isEmpty()) {
            this.targetPos = grounds.get(world.random.nextInt(grounds.size()));
            this.path = self.getNavigation().createPath(targetPos, accuracy);
        } else {
            // 地面が見つからない場合はターゲットの位置を暫定的な目標にする
            this.targetPos = target.blockPosition();
            this.path = self.getNavigation().createPath(targetPos, accuracy);
        }
    }

    @Override
    public boolean needsMoveFlag() {
        return true;
    }

    @Override
    public void tick() {
        if (!baseRule()) { return; }

        PathNavigation navigation = self.getNavigation();
        LivingEntity target = self.getTarget();

        // ターゲットを注視し続ける
        self.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // 経路の更新（定期的な再検索、または移動完了時、またはスタック時）
        if (navigation.isDone() || task.getCurrent() % 40 == 0 || navigation.isStuck()) {
            selectTargetPos();
            if (targetPos != null) {
                this.path = navigation.createPath(targetPos, accuracy);
                if (path != null && path.canReach()) {
                    navigation.moveTo(path, speed);
                } else {
                    // 周囲への回り込みパスが見つからない場合は、ターゲットへ直接向かう（フリーズ防止）
                    navigation.moveTo(target, speed);
                }
            } else {
                // 移動先が見つからない場合もターゲットへ直接向かう
                navigation.moveTo(target, speed);
            }
        }

        this.task.next();
    }

    @Override
    public boolean canContinueToUse() {
        return baseRule() && ticking && !(targetPos.getCenter().closerThan(self.position(), 3.0)) && !task.isComplete();
    }

    @Override
    public void stop() {
        super.stop();
        this.ticking = false;

        if (baseRule()) {
            self.getNavigation().moveTo(self.getTarget(), speed);
        }
    }
}
