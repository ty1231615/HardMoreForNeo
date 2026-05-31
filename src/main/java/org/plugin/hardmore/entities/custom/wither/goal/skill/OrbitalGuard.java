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
import org.plugin.hardmore.utility.Progress;

import java.util.Objects;

public class OrbitalGuard<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;

    public OrbitalGuard(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Activation Phase
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 2.0F, 1.0F);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 2. Orbiting Phase
        FrameTask<Option, TaskState> orbitTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                double radius = 3.5;
                int count = 3;
                long ticks = entity.tickCount;

                for (int i = 0; i < count; i++) {
                    double angle = Math.toRadians((ticks * 15) + (i * (360.0 / count)));
                    double x = entity.getX() + Math.cos(angle) * radius;
                    double z = entity.getZ() + Math.sin(angle) * radius;
                    double y = entity.getY() + 1.0 + Math.sin(Math.toRadians(ticks * 5)) * 0.5;

                    level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 5, 0.1, 0.1, 0.1, 0.05);
                    level.sendParticles(ParticleTypes.CRIT, x, y, z, 1, 0, 0, 0, 0);

                    // Damage entities near the orbital points
                    Vec3 orbitPos = new Vec3(x, y, z);
                    level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius + 1.0), e -> e != entity).forEach(e -> {
                        if (e.position().distanceTo(orbitPos) < 1.5) {
                            e.hurt(level.damageSources().mobAttack(entity), 6.0F);
                            Vec3 knockback = e.position().subtract(entity.position()).normalize().scale(1.5);
                            e.addDeltaMovement(new Vec3(knockback.x, 0.4, knockback.z));
                            e.hurtMarked = true;
                        }
                    });
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        orbitTask.setRepeat(new Progress(0, 160, 1)); // 8 seconds
        line.addTask(orbitTask);

        // 3. End
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
