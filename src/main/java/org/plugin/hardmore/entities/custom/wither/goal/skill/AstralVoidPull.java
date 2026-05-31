package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.*;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.List;
import java.util.Objects;

public class AstralVoidPull<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;

    public AstralVoidPull(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Preparation: Visual and Sound effects
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 5.0F, 0.5F);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getEyeY(), entity.getZ(), 100, 2.0, 2.0, 2.0, 0.1);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 2. Pulling Stage: Drag nearby entities towards the boss
        FrameTask<Option, TaskState> pullTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                // 爆発範囲の予兆表示 (12ブロック)
                IndicatorUtility.drawCircleIndicator(level, entity.position(), 12.0);

                Vec3 center = entity.position();
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(32.0), e -> e != entity);
                
                for (LivingEntity target : targets) {
                    Vec3 dir = center.subtract(target.position()).normalize();
                    double dist = target.distanceTo(entity);
                    double strength = Math.min(1.5, 5.0 / Math.max(1.0, dist));
                    target.addDeltaMovement(dir.scale(strength));
                    target.hurtMarked = true;

                    if (level.random.nextFloat() < 0.1f) {
                        level.sendParticles(ParticleTypes.PORTAL, target.getX(), target.getY() + 1, target.getZ(), 5, 0.2, 0.2, 0.2, 0.05);
                    }
                }
                
                if (entity.tickCount % 5 == 0) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
                
                level.sendParticles(ParticleTypes.LARGE_SMOKE, entity.getX(), entity.getY(), entity.getZ(), 10, 1.0, 1.0, 1.0, 0.05);
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        pullTask.setRepeat(new Progress(0, 40, 1));
        line.addTask(pullTask);

        // 3. Climax: Massive Explosion and Debuffs
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.explode(entity, entity.getX(), entity.getY() + 1.0, entity.getZ(), 12.0F, Level.ExplosionInteraction.NONE);
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 4.0F, 0.5F);
                
                level.sendParticles(ParticleTypes.SONIC_BOOM, entity.getX(), entity.getY() + 1, entity.getZ(), 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.DRAGON_BREATH, entity.getX(), entity.getY(), entity.getZ(), 500, 5.0, 2.0, 5.0, 0.2);

                List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, entity.getBoundingBox().inflate(20.0));
                for (ServerPlayer p : players) {
                    p.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 4));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
                }
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 4. End
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 10));

        this.handler.addTaskLine(line);
    }
}
