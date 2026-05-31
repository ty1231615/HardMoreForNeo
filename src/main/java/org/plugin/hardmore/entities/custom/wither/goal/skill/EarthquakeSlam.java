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

import java.util.List;
import java.util.Objects;

public class EarthquakeSlam<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;
    private final float damage;
    private final double baseRadius;

    public EarthquakeSlam(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double baseRadius, float damage, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime, activationRange);
        this.handler = handler;
        this.damage = damage;
        this.baseRadius = baseRadius;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        double radius = baseRadius + (level * 0.1);

        // 1. Preparation: Visual smoke and low growl
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2.0F, 0.5F);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, entity.getX(), entity.getY(), entity.getZ(), 30, 1.0, 0.1, 1.0, 0.02);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 2. Delay with visual indicator
        FrameTask<Option, TaskState> delayTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                IndicatorUtility.drawCircleIndicator(level, entity.position(), radius);
                
                // 収束するパーティクルで予兆を強調
                level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY() + 0.5, entity.getZ(), 5, 5.0, 0.5, 5.0, -0.5);
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        delayTask.setRepeat(new Progress(0, 15, 1));
        line.addTask(delayTask);

        // 3. The Slam: High damage and knockback
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.8F);
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, entity.getX(), entity.getY(), entity.getZ(), 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, entity.getX(), entity.getY(), entity.getZ(), 100, 3.0, 0.5, 3.0, 0.1);

                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius), e -> e != entity);
                for (LivingEntity target : targets) {
                    double dist = target.distanceTo(entity);
                    if (dist <= radius) {
                        // Apply damage
                        target.hurt(level.damageSources().mobAttack(entity), damage);
                        
                        // Strong Knockback
                        Vec3 dir = target.position().subtract(entity.position()).normalize();
                        double strength = (1.0 - (dist / radius)) * 2.5;
                        target.addDeltaMovement(new Vec3(dir.x * strength, 0.8, dir.z * strength));
                        target.hurtMarked = true;
                    }
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
