package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.Objects;

public class SpiralEvokerFangs<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public SpiralEvokerFangs(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public boolean canUse() {
        Entity target = this.self.getTarget();
        if (Objects.nonNull(target)) {
            return this.self.hasLineOfSight(target);
        }
        return false;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        
        // パラメータの計算と制限
        int duration = Math.min(200, 100 + (level * 1)); // 最大10秒 (200 ticks)
        double spiralSpeed = 0.35 + (level * 0.001); // 2チックごとのため少し速めに
        double maxRadius = Math.min(20.0, 10.0 + (level * 0.05)); // 最大20ブロック
        double convergenceSpeed = maxRadius / (duration / 2.0);

        // 初期位置をターゲットの足元に固定
        LivingEntity initialTarget = self.getTarget();
        final Vec3 centerPos = initialTarget != null ? initialTarget.position() : self.position();

        // 1. Warning Phase (インジケーター表示)
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel level) {
                IndicatorUtility.drawCircleIndicator(level, centerPos, maxRadius);
                if (entity.tickCount % 5 == 0) {
                    level.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.0F, 0.8F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 30, 1)); // 1.5秒の猶予
        line.addTask(warningTask);

        // 2. Attack Phase (2チックごとに生成)
        for (int i = 0; i < duration; i += 2) {
            final int step = i / 2;
            line.addTask(new FrameTask<>(opt -> {
                Mob entity = opt.EntitySupplier().get();
                if (entity != null && entity.level() instanceof ServerLevel level) {
                    double angle = step * spiralSpeed;
                    double radius = Math.max(0, maxRadius - (step * convergenceSpeed));

                    int spiralCount = 3 + (this.level / 30);
                    double angleOffset = Math.PI * 2 / spiralCount;

                    for (int j = 0; j < spiralCount; j++) {
                        double currentAngle = angle + (j * angleOffset);
                        double x = centerPos.x + Math.cos(currentAngle) * radius;
                        double z = centerPos.z + Math.sin(currentAngle) * radius;
                        double y = centerPos.y;

                        // 地面判定の最適化
                        BlockPos pos = BlockPos.containing(x, y + 2, z);
                        boolean found = false;
                        for (int dy = 0; dy <= 4; dy++) {
                            BlockPos checkPos = pos.below(dy);
                            if (level.getBlockState(checkPos).isSolidRender(level, checkPos)) {
                                y = checkPos.getY() + 1.0;
                                found = true;
                                break;
                            }
                        }
                        if (!found) continue;

                        EvokerFangs fangs = new EvokerFangs(level, x, y, z, (float) Math.toDegrees(currentAngle), 0, entity);
                        fangs.addTag("hardmore_laceration");
                        level.addFreshEntity(fangs);
                    }

                    if (step % 3 == 0) {
                        level.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 0.4F, 1.2F);
                    }
                }
                return TaskState.SUCCESS;
            }, TaskType.AFTER_STANDING, 2)); // 間隔を2チックに設定
        }

        this.handler.addTaskLine(line);
        this.ticking = false;
    }
}
