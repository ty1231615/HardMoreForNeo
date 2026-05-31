package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class VolcanicEruption<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public VolcanicEruption(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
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
        List<Vec3> eruptionPoints = new ArrayList<>();

        // 1. Target Selection & Warning
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                if (eruptionPoints.isEmpty()) {
                    for (int i = 0; i < 5 + (level / 20); i++) {
                        double angle = world.random.nextDouble() * 2 * Math.PI;
                        double dist = 4.0 + world.random.nextDouble() * 8.0;
                        eruptionPoints.add(entity.position().add(Math.cos(angle) * dist, 0, Math.sin(angle) * dist));
                    }
                }
                for (Vec3 p : eruptionPoints) {
                    IndicatorUtility.drawCircleIndicator(world, p, 2.5);
                    world.sendParticles(ParticleTypes.LAVA, p.x, p.y + 0.1, p.z, 2, 0.5, 0.1, 0.5, 0.01);
                }
                if (entity.tickCount % 10 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.LAVA_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 30, 1));
        line.addTask(warningTask);

        // 2. Eruption
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                for (Vec3 p : eruptionPoints) {
                    world.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F, 1.5F);
                    world.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 50, 0.5, 3.0, 0.5, 0.1);
                    world.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 20, 0.5, 1.0, 0.5, 0.1);
                    
                    world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(20), e -> e != entity && e.position().distanceToSqr(p) <= 2.5 * 2.5).forEach(e -> {
                        e.hurt(world.damageSources().mobAttack(entity), 5.0F + (level * 0.7F));
                        e.setRemainingFireTicks(100);
                        e.setDeltaMovement(0, 0.8, 0);
                        e.hurtMarked = true;
                    });
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
