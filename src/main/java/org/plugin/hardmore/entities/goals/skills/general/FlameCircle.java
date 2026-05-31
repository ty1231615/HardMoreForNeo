package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

public class FlameCircle<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final int baseRange;

    public FlameCircle(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, int baseRange, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.baseRange = baseRange;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        float damage = 3.0F + (level * 0.4F); // 基礎ダメージを下げ、倍率を増加
        int maxRadius = baseRange + (level / 40); // 基礎範囲を拡大、倍率を抑制 (旧: 5 + level/20)

        // 1. Warning Phase
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawCircleIndicator(world, entity.position(), maxRadius);
                if (entity.tickCount % 5 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 1.2F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 15, 1));
        line.addTask(warningTask);

        for (int r = 1; r <= maxRadius; r++) {
            final int radius = r;
            line.addTask(new FrameTask<>(opt -> {
                Mob entity = opt.EntitySupplier().get();
                if (entity != null && entity.level() instanceof ServerLevel level) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.0F, 1.0F);
                    for (int i = 0; i < 360; i += 10) {
                        double rad = Math.toRadians(i);
                        double x = entity.getX() + Math.cos(rad) * radius;
                        double z = entity.getZ() + Math.sin(rad) * radius;
                        level.sendParticles(ParticleTypes.FLAME, x, entity.getY(), z, 5, 0.1, 0.1, 0.1, 0.05);
                    }
                    level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius), e -> e != entity).forEach(target -> {
                        if (Math.abs(target.distanceTo(entity) - radius) < 1.5) {
                            target.hurt(level.damageSources().mobAttack(entity), damage);
                            target.setRemainingFireTicks(60);
                        }
                    });
                }
                return TaskState.SUCCESS;
            }, TaskType.AFTER_STANDING, 2));
        }

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
