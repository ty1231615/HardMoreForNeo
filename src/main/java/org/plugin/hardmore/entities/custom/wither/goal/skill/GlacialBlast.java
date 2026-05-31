package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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

public class GlacialBlast<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;
    private final float damage;
    private final double baseRadius;

    public GlacialBlast(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double baseRadius, float damage, TaskHandler<Option, TaskState> handler) {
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

        // 1. Charging Phase
        FrameTask<Option, TaskState> chargeTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                IndicatorUtility.drawCircleIndicator(level, entity.position(), radius);
                
                for (int i = 0; i < 5; i++) {
                    double theta = level.random.nextDouble() * 2 * Math.PI;
                    double x = entity.getX() + Math.cos(theta) * 4.0;
                    double z = entity.getZ() + Math.sin(theta) * 4.0;
                    level.sendParticles(ParticleTypes.SNOWFLAKE, x, entity.getY() + 1.0, z, 1, 0, 0, 0, -0.05);
                }
                if (entity.tickCount % 5 == 0) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SNOW_STEP, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        chargeTask.setRepeat(new Progress(0, 30, 1));
        line.addTask(chargeTask);

        // 2. Blast Phase
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 3.0F, 0.5F);
                
                for (int r = 1; r <= radius; r++) {
                    for (int i = 0; i < 36; i++) {
                        double rad = Math.toRadians(i * 10);
                        level.sendParticles(ParticleTypes.SNOWFLAKE, entity.getX() + Math.cos(rad) * r, entity.getY() + 0.5, entity.getZ() + Math.sin(rad) * r, 1, 0, 0, 0, 0);
                    }
                }

                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius), e -> e != entity);
                for (LivingEntity target : targets) {
                    target.hurt(level.damageSources().mobAttack(entity), this.damage);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 9));
                    target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 4));
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
