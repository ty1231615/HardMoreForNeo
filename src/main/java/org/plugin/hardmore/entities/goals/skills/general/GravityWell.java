package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import org.plugin.hardmore.utility.Progress;

import java.util.Objects;

public class GravityWell<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double baseRange;

    public GravityWell(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double baseRange, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.baseRange = baseRange;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        double range = baseRange + (level * 0.05);
        float burstDamage = 5.0F + (level * 1.2F); // 爆発ダメージを強化
        float pressureDamage = 1.0F + (level * 0.1F); // 持続ダメージ

        // 1. Event Horizon: 強力な吸引と圧力 (約2秒)
        FrameTask<Option, TaskState> suctionTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawCircleIndicator(world, entity.position(), range);
                
                // 吸引パーティクル（外から中へ）
                for (int i = 0; i < 5; i++) {
                    double angle = world.random.nextDouble() * 2 * Math.PI;
                    double dist = range;
                    Vec3 p = entity.position().add(Math.cos(angle) * dist, 0.5, Math.sin(angle) * dist);
                    Vec3 toCenter = entity.position().add(0, 0.5, 0).subtract(p).normalize().scale(0.3);
                    world.sendParticles(ParticleTypes.REVERSE_PORTAL, p.x, p.y, p.z, 1, toCenter.x, toCenter.y, toCenter.z, 0.1);
                }

                world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(range), e -> e != entity).forEach(target -> {
                    // 中心への吸引
                    Vec3 pull = entity.position().subtract(target.position()).normalize().scale(0.25);
                    target.addDeltaMovement(new Vec3(pull.x, -0.2, pull.z)); // 地面に押し付けつつ吸い寄せる
                    
                    // 持続ダメージとデバフ
                    if (entity.tickCount % 10 == 0) {
                        target.hurt(world.damageSources().mobAttack(entity), pressureDamage);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3));
                    }
                    target.hurtMarked = true;
                });

                if (entity.tickCount % 5 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        suctionTask.setRepeat(new Progress(0, 40, 1));
        line.addTask(suctionTask);

        // 2. Gravitational Collapse: 特異点の崩壊
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.2F);
                world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, entity.getX(), entity.getY() + 1.0, entity.getZ(), 1, 0, 0, 0, 0);
                world.sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + 1.0, entity.getZ(), 100, 1.0, 1.0, 1.0, 0.2);

                world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(range + 2), e -> e != entity).forEach(target -> {
                    target.hurt(world.damageSources().mobAttack(entity), burstDamage);
                    // 崩壊による衝撃で吹き飛ばす
                    Vec3 blast = target.position().subtract(entity.position()).normalize().scale(1.5);
                    target.setDeltaMovement(blast.add(0, 0.5, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                    target.hurtMarked = true;
                });
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
