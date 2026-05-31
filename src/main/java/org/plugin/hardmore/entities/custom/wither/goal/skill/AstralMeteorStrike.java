package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.WitherSkull;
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

public class AstralMeteorStrike<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;
    private final List<Vec3> targetPositions = new ArrayList<>();

    public AstralMeteorStrike(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        targetPositions.clear();
        float impactDamage = 15.0F + (level * 1.5F); // 最終爆発の大ダメージ

        // 1. Celestial Alignment: 予兆とターゲット確定 (約1.5秒)
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0F, 0.5F);
                
                // ターゲットの位置を記録
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(32.0), e -> e != entity);
                for (LivingEntity t : targets) {
                    targetPositions.add(t.position());
                }
                // ボスの足元も最終インパクトの対象にする
                targetPositions.add(entity.position());
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel level) {
                for (Vec3 pos : targetPositions) {
                    IndicatorUtility.drawCircleIndicator(level, pos, 5.0);
                    level.sendParticles(ParticleTypes.SOUL, pos.x, pos.y + 0.1, pos.z, 5, 2.0, 0.1, 2.0, 0.02);
                }
                if (entity.tickCount % 5 == 0) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GHAST_WARN, SoundSource.HOSTILE, 2.0F, 0.2F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 30, 1));
        line.addTask(warningTask);

        // 2. Starfall Rain: 降り注ぐ星屑 (約2秒)
        FrameTask<Option, TaskState> rainTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                if (targetPositions.isEmpty()) return TaskState.SUCCESS;
                for (int i = 0; i < 3; i++) {
                    Vec3 basePos = targetPositions.get(world.random.nextInt(targetPositions.size()));
                    double ox = (world.random.nextDouble() - 0.5) * 10;
                    double oz = (world.random.nextDouble() - 0.5) * 10;
                    Vec3 spawnPos = basePos.add(ox, 25, oz);
                    
                    WitherSkull skull = new WitherSkull(EntityType.WITHER_SKULL, world);
                    skull.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                    skull.setDeltaMovement(0, -2.5, 0);
                    skull.getPersistentData().putBoolean("hardmore_meteor", true);
                    world.addFreshEntity(skull);
                    
                    world.sendParticles(ParticleTypes.DRAGON_BREATH, spawnPos.x, spawnPos.y, spawnPos.z, 10, 0.5, 0.5, 0.5, 0.1);
                }
                if (entity.tickCount % 4 == 0) {
                    world.playSound(null, entity.getX(), entity.getY() + 20, entity.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.HOSTILE, 2.0F, 0.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        rainTask.setRepeat(new Progress(0, 40, 2));
        line.addTask(rainTask);

        // 3. Grand Impact: 巨大な極大隕石の落下
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 5.0F, 0.5F);
                
                for (Vec3 pos : targetPositions) {
                    // インパクト演出
                    world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
                    world.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 1.0, pos.z, 5, 0, 0, 0, 0);
                    world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 1.0, pos.z, 5, 2.0, 2.0, 2.0, 0);
                    world.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 200, 5.0, 2.0, 5.0, 0.1);
                    world.sendParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 100, 3.0, 1.0, 3.0, 0.5);

                    world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(40), e -> e != entity && e.position().distanceToSqr(pos) <= 8 * 8).forEach(target -> {
                        target.hurt(world.damageSources().mobAttack(entity), impactDamage);
                        target.setDeltaMovement(target.position().subtract(pos).normalize().scale(3.0).add(0, 1.0, 0));
                        target.setRemainingFireTicks(200);
                        target.hurtMarked = true;
                    });
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 10));

        this.handler.addTaskLine(line);
    }
}
