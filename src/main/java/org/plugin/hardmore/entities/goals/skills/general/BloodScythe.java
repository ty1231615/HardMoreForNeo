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

import java.util.List;

public class BloodScythe<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double baseRange;

    public BloodScythe(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double baseRange, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.baseRange = baseRange;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        double range = baseRange + (level * 0.05);

        // 1. Preparation
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WITHER_HURT, SoundSource.HOSTILE, 1.0F, 0.5F);
                IndicatorUtility.drawCircleIndicator(world, entity.position(), range);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 10));

        // 2. Scythe Sweep
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 0.5F);
                
                // Visual Effect: Red particles in a ring
                for (int i = 0; i < 360; i += 10) {
                    double rad = Math.toRadians(i);
                    double x = entity.getX() + Math.cos(rad) * range;
                    double z = entity.getZ() + Math.sin(rad) * range;
                    world.sendParticles(ParticleTypes.DAMAGE_INDICATOR, x, entity.getY() + 1.0, z, 1, 0, 0, 0, 0);
                }

                List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(range), e -> e != entity);
                float totalDamageDealt = 0;
                for (LivingEntity target : targets) {
                    float damage = 3.0F + (level * 0.4F);
                    if (target.hurt(world.damageSources().mobAttack(entity), damage)) {
                        totalDamageDealt += damage;
                    }
                }

                if (totalDamageDealt > 0) {
                    entity.heal(totalDamageDealt * 0.2F);
                    world.sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY() + 2.0, entity.getZ(), 5, 0.5, 0.5, 0.5, 0.1);
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
