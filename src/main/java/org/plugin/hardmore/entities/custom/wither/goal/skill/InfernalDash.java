package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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

public class InfernalDash<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;

    public InfernalDash(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Aim Phase with Indicator
        FrameTask<Option, TaskState> aimTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity) && Objects.nonNull(target) && entity.level() instanceof ServerLevel level) {
                Vec3 dir = target.position().subtract(entity.position()).normalize();
                Vec3 end = entity.position().add(dir.scale(20)); // 20ブロック先までインジケーターを表示
                IndicatorUtility.drawLineIndicator(level, entity.position(), end);

                if (entity.tickCount % 5 == 0) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
                level.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY() + 1, entity.getZ(), 5, 0.5, 0.5, 0.5, 0.1);
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        aimTask.setRepeat(new Progress(0, 15, 1));
        line.addTask(aimTask);

        // 2. Dash & Trail Phase
        FrameTask<Option, TaskState> dashTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity) && Objects.nonNull(target) && entity.level() instanceof ServerLevel level) {
                Vec3 dir = target.position().subtract(entity.position()).normalize();
                entity.setDeltaMovement(dir.scale(1.2));
                entity.hurtMarked = true;

                // Trail particles
                level.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY(), entity.getZ(), 10, 0.2, 0.1, 0.2, 0.02);
                level.sendParticles(ParticleTypes.LAVA, entity.getX(), entity.getY(), entity.getZ(), 2, 0.2, 0.1, 0.2, 0);

                // Damage in path
                level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(1.5), e -> e != entity).forEach(e -> {
                    e.hurt(level.damageSources().mobAttack(entity), 8.0F);
                    e.setRemainingFireTicks(60);
                });
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        dashTask.setRepeat(new Progress(0, 20, 1));
        line.addTask(dashTask);

        // 3. End Phase
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
