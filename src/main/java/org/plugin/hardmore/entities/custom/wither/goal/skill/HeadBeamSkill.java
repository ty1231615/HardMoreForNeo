package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.projectiles.BeamEntity;
import org.plugin.hardmore.entities.task.*;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

public class HeadBeamSkill<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {

    private final TaskHandler<Option, TaskState> handler;
    private final float damage;
    private final int duration;
    private BeamEntity currentBeam;

    public HeadBeamSkill(Mob entity, double activeRange, double probability, int activeTime, int additionCooltime, float damage, int duration, TaskHandler<Option, TaskState> taskHandler) {
        super(entity, activeRange, probability, activeTime, additionCooltime);
        this.handler = taskHandler;
        this.damage = damage;
        this.duration = duration;
    }

    @Override
    public void start() {
        this.ticking = true;
        this.runTask();
    }

    public void runTask() {
        this.setFlags(EnumSet.of(Flag.LOOK, Flag.MOVE));
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Charge up stage
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0F, 1.5F);
                level.sendParticles(ParticleTypes.FLASH, entity.getX(), entity.getEyeY(), entity.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 2. Firing stage
        line.addTask(new FrameTask<Option, TaskState>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                // ビームエンティティの生成
                this.currentBeam = new BeamEntity(ModEntities.BEAM.get(), level);
                // 汎用ビームは黄色がかった白に設定
                this.currentBeam.setBeamColor(1.0F, 1.0F, 0.6F);
                this.currentBeam.setRadius(0.25F);
                this.currentBeam.setGlow(1.0F);
                this.currentBeam.setPos(entity.getEyePosition());
                this.currentBeam.setLifeTime(duration + 5);
                level.addFreshEntity(this.currentBeam);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        FrameTask<Option, TaskState> fireBeam = new FrameTask<Option, TaskState>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level && currentBeam != null && currentBeam.isAlive()) {
                if (Objects.nonNull(target)) {
                    entity.getLookControl().setLookAt(target, 10.0F, 10.0F);
                }

                Vec3 start = entity.getEyePosition();
                Vec3 look = entity.getLookAngle();
                double maxRange = 48.0; // 射程を少し短くして負荷を軽減
                Vec3 end = start.add(look.scale(maxRange));

                // ブロックとの衝突判定
                BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
                Vec3 actualEnd = blockHit.getLocation();

                // ビームエンティティの更新
                currentBeam.setPos(start);
                currentBeam.setTargetPos(actualEnd);

                // ヒットエフェクト (頻度を下げて負荷軽減)
                if (entity.tickCount % 2 == 0) {
                    level.sendParticles(ParticleTypes.FLASH, actualEnd.x, actualEnd.y, actualEnd.z, 1, 0, 0, 0, 0);
                }

                // エンティティへのダメージ判定 (セグメント化して負荷軽減)
                double distance = start.distanceTo(actualEnd);
                Vec3 dir = actualEnd.subtract(start).normalize();
                java.util.Set<Integer> processedEntities = new java.util.HashSet<>();

                for (double d = 0; d < distance; d += 8.0) {
                    double currentStep = Math.min(8.0, distance - d);
                    Vec3 segmentStart = start.add(dir.scale(d));
                    Vec3 segmentEnd = segmentStart.add(dir.scale(currentStep));
                    AABB segmentAABB = new AABB(segmentStart, segmentEnd).inflate(0.5);

                    List<Entity> hitEntities = level.getEntities(entity, segmentAABB);
                    for (Entity hit : hitEntities) {
                        if (hit instanceof LivingEntity living && hit.isAlive() && !processedEntities.contains(hit.getId())) {
                            if (hit.getBoundingBox().inflate(0.5).clip(start, actualEnd).isPresent()) {
                                living.hurt(level.damageSources().mobAttack(entity), damage);
                                living.invulnerableTime = 0; // 連続ダメージを可能にする
                                processedEntities.add(hit.getId());
                            }
                        }
                    }
                }
                
                if (entity.tickCount % 5 == 0) {
                    level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.0F, 2.0F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        fireBeam.setRepeat(new Progress(0, duration, 1));
        line.addTask(fireBeam);

        // 3. End stage
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity)) {
                if (currentBeam != null) {
                    currentBeam.setLifeTime(0);
                    currentBeam.discard();
                }
                this.getFlags().remove(Flag.LOOK);
                this.getFlags().remove(Flag.MOVE);
                this.ticking = false;
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 5));

        handler.addTaskLine(line);
    }
}
