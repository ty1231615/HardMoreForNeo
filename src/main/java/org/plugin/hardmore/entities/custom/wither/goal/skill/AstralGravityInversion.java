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

public class AstralGravityInversion<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;

    public AstralGravityInversion(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        final java.util.List<Vec3> targetPositions = new java.util.ArrayList<>();
        float damage = 6.0F + (level * 0.8F);

        // 1. Astral Stasis (Warning Phase): Capture positions and suspend reality (约2.5秒)
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                if (targetPositions.isEmpty()) {
                    level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(20.0), e -> e != entity)
                        .forEach(e -> targetPositions.add(e.position()));
                }

                if (entity.tickCount % 10 == 0) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_EYE_DEATH, SoundSource.HOSTILE, 2.0F, 0.5F);
                }

                for (Vec3 pos : targetPositions) {
                    IndicatorUtility.drawCircleIndicator(level, pos, 6.0);
                    // 宇宙のようなキラキラした粒子
                    level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 0.5, pos.z, 3, 2.0, 0.5, 2.0, 0.05);
                    level.sendParticles(ParticleTypes.DRAGON_BREATH, pos.x, pos.y + 0.1, pos.z, 5, 3.0, 0.1, 3.0, 0.02);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 50, 1));
        line.addTask(warningTask);

        // 2. Reality Flip: Gravity is inverted violently
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3.0F, 0.5F);
                
                for (Vec3 pos : targetPositions) {
                    List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos.x - 6, pos.y - 2, pos.z - 6, pos.x + 6, pos.y + 2, pos.z + 6), e -> e != entity);
                    for (LivingEntity t : targets) {
                        t.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, 10)); // 高速打ち上げ
                        level.sendParticles(ParticleTypes.REVERSE_PORTAL, t.getX(), t.getY(), t.getZ(), 20, 0.5, 1.0, 0.5, 0.2);
                        t.hurtMarked = true;
                    }
                }
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 3. Zero-G suspension
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel world) {
                List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(40.0), e -> e != entity);
                for (LivingEntity t : targets) {
                    if (t.hasEffect(MobEffects.LEVITATION)) {
                        t.setDeltaMovement(t.getDeltaMovement().x, 0.05, t.getDeltaMovement().z); // 空中で静止
                        world.sendParticles(ParticleTypes.ENCHANT, t.getX(), t.getY(), t.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
                        t.hurtMarked = true;
                    }
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 1)).setRepeat(new Progress(0, 20, 1));

        // 4. Starfall Impact: Violent downward slam
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 2.0F, 0.5F);
                
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(40.0), e -> e != entity);
                for (LivingEntity t : targets) {
                    if (t.getY() > entity.getY() + 2.0) {
                        t.removeEffect(MobEffects.LEVITATION);
                        t.setDeltaMovement(0, -4.0, 0); // 超高速叩きつけ
                        t.hurtMarked = true;
                        // 落下中に炎の粒子
                        level.sendParticles(ParticleTypes.FLAME, t.getX(), t.getY(), t.getZ(), 20, 0.2, 0.5, 0.2, 0.1);
                    }
                }
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 5. Cosmic Burst: Final shockwave on ground hit
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(40.0), e -> e != entity);
                for (LivingEntity t : targets) {
                    if (t.onGround()) {
                        t.hurt(level.damageSources().mobAttack(entity), damage);
                        level.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 0.5F);
                        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, t.getX(), t.getY(), t.getZ(), 1, 0, 0, 0, 0);
                        level.sendParticles(ParticleTypes.WITCH, t.getX(), t.getY(), t.getZ(), 50, 2.0, 0.5, 2.0, 0.1);
                    }
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 15));

        this.handler.addTaskLine(line);
    }
}
