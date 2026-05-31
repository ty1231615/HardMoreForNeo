package org.plugin.hardmore.entities.goals.skills.general;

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
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.Objects;

public class SolarFlare<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double baseRadius;

    public SolarFlare(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double baseRadius, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.baseRadius = baseRadius;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        LivingEntity target = self.getTarget();
        if (target == null) {
            this.ticking = false;
            return;
        }
        Vec3 targetPos = target.position();
        double radius = baseRadius + (level * 0.1);

        // 1. Warning Phase
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawCircleIndicator(world, targetPos, radius);
                world.sendParticles(ParticleTypes.FLAME, targetPos.x, targetPos.y + 0.1, targetPos.z, 10, radius, 0.5, radius, 0.01);
                if (entity.tickCount % 10 == 0) {
                    world.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.FIRE_AMBIENT, SoundSource.HOSTILE, 1.0F, 1.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 30, 1));
        line.addTask(warningTask);

        // 2. Flare Phase
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 1.2F);
                world.sendParticles(ParticleTypes.FLASH, targetPos.x, targetPos.y + 1.0, targetPos.z, 1, 0, 0, 0, 0);
                world.sendParticles(ParticleTypes.LAVA, targetPos.x, targetPos.y + 0.5, targetPos.z, 50, radius / 2, 1.0, radius / 2, 0.2);

                world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(30), e -> e != entity && e.position().distanceToSqr(targetPos) <= radius * radius).forEach(e -> {
                    e.hurt(world.damageSources().mobAttack(entity), 4.0F + (level * 0.6F));
                    e.setRemainingFireTicks((5 + (level / 10)) * 20);
                });
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
