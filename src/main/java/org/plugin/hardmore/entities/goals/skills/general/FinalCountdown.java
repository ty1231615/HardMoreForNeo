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

public class FinalCountdown<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double baseRadius;

    public FinalCountdown(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double baseRadius, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.baseRadius = baseRadius;
    }

    @Override
    public boolean canUse() {
        return super.canUse() && self.getHealth() < self.getMaxHealth() * 0.3F;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        double radius = baseRadius + (level * 0.1);

        // 1. Charging
        FrameTask<Option, TaskState> chargingTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawCircleIndicator(world, entity.position(), radius);
                if (entity.tickCount % 10 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1.0F, 0.5F + (float) (entity.tickCount % 20) / 20.0F);
                }
                world.sendParticles(ParticleTypes.LARGE_SMOKE, entity.getX(), entity.getY() + 1.0, entity.getZ(), 5, 0.5, 0.5, 0.5, 0.05);
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        chargingTask.setRepeat(new Progress(0, 60, 1));
        line.addTask(chargingTask);

        // 2. Explosion
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.explode(entity, entity.getX(), entity.getY(), entity.getZ(), 5.0F + (level * 0.05F), true, ServerLevel.ExplosionInteraction.MOB);
                world.sendParticles(ParticleTypes.FLASH, entity.getX(), entity.getY() + 1.0, entity.getZ(), 5, 1.0, 1.0, 1.0, 0.1);
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
