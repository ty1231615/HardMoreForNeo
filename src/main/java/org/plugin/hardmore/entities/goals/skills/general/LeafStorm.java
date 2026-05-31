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
import org.plugin.hardmore.utility.Progress;

import java.util.List;

public class LeafStorm<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double baseRadius;

    public LeafStorm(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double baseRadius, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.baseRadius = baseRadius;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        double radius = baseRadius + (level * 0.05);

        FrameTask<Option, TaskState> stormTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                if (entity.tickCount % 5 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GRASS_STEP, SoundSource.HOSTILE, 1.0F, 1.5F);
                }
                
                // Swirling particles
                for (int i = 0; i < 5; i++) {
                    double angle = world.random.nextDouble() * 2 * Math.PI;
                    double r = world.random.nextDouble() * radius;
                    double x = entity.getX() + Math.cos(angle) * r;
                    double z = entity.getZ() + Math.sin(angle) * r;
                    world.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, entity.getY() + world.random.nextDouble() * 2, z, 1, 0, 0, 0, 0.05);
                }

                if (entity.tickCount % 10 == 0) {
                    List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius), e -> e != entity);
                    for (LivingEntity target : targets) {
                        target.hurt(world.damageSources().mobAttack(entity), 0.5F + (level * 0.15F));
                    }
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        stormTask.setRepeat(new Progress(0, 100, 1));
        line.addTask(stormTask);

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
