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

import java.util.List;

public class SonicBoom<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;

    public SonicBoom(Mob self, double activationRange, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        double range = 10.0 + (level * 0.1);
        double angle = 60.0;

        // 1. Warning
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawSectorIndicator(world, entity.position(), entity.getLookAngle(), range, angle);
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 0.5F);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 20));

        // 2. Boom
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0F, 1.0F);
                
                Vec3 look = entity.getLookAngle();
                List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(range), e -> {
                    if (e == entity) return false;
                    Vec3 toTarget = e.position().subtract(entity.position()).normalize();
                    return toTarget.dot(look) > Math.cos(Math.toRadians(angle / 2)) && e.position().distanceToSqr(entity.position()) <= range * range;
                });

                for (LivingEntity target : targets) {
                    target.hurt(world.damageSources().sonicBoom(entity), 5.0F + (level * 0.7F));
                    Vec3 knockback = target.position().subtract(entity.position()).normalize().scale(2.0);
                    target.setDeltaMovement(knockback.x, 0.5, knockback.z);
                    target.hurtMarked = true;
                    world.sendParticles(ParticleTypes.SONIC_BOOM, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0, 0, 0, 0);
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
