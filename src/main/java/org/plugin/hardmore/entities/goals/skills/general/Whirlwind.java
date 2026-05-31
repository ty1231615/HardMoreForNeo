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
import org.plugin.hardmore.utility.Progress;

public class Whirlwind<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double baseSuctionRange;

    public Whirlwind(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double baseSuctionRange, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.baseSuctionRange = baseSuctionRange;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        int duration = 40 + (level / 4); 
        double attackRange = 3.0; // 攻撃範囲を3ブロックに固定化
        double suctionRange = baseSuctionRange + (level * 0.1); // 吸引範囲はレベルに応じて増加
        float damage = 0.5F + (level * 0.2F); 

        // 1. Warning Phase
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawCircleIndicator(world, entity.position(), suctionRange);
                if (entity.tickCount % 5 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 1.8F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 10, 1));
        line.addTask(warningTask);

        for (int i = 0; i < duration; i++) {
            final int tick = i;
            line.addTask(new FrameTask<>(opt -> {
                Mob entity = opt.EntitySupplier().get();
                if (entity != null && entity.level() instanceof ServerLevel level) {
                    if (tick % 5 == 0) {
                        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.5F, 0.5F);
                    }
                    
                    // パーティクル演出：吸引範囲に合わせて雲を表示
                    double angle = tick * 0.5;
                    double px = entity.getX() + Math.cos(angle) * suctionRange * 0.5;
                    double pz = entity.getZ() + Math.sin(angle) * suctionRange * 0.5;
                    level.sendParticles(ParticleTypes.CLOUD, px, entity.getY() + 0.5, pz, 2, 0.1, 0.1, 0.1, 0.05);
                    
                    // 攻撃演出：攻撃範囲に合わせてなぎ払いを表示
                    if (tick % 2 == 0) {
                        level.sendParticles(ParticleTypes.SWEEP_ATTACK, entity.getX(), entity.getY() + 1.0, entity.getZ(), 1, attackRange / 2, 0.2, attackRange / 2, 0.0);
                    }
                    
                    level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(suctionRange), e -> e != entity).forEach(target -> {
                        double distSq = target.distanceToSqr(entity);
                        double dist = Math.sqrt(distSq);

                        // 吸引処理
                        double pullStrength = 0.2 * (1.0 - Math.min(1.0, dist / suctionRange));
                        Vec3 pull = entity.position().subtract(target.position()).normalize().scale(pullStrength);
                        target.addDeltaMovement(pull);
                        
                        // 攻撃処理 (攻撃範囲内の場合のみ)
                        if (dist <= attackRange && tick % 5 == 0) {
                            target.hurt(level.damageSources().mobAttack(entity), damage);
                        }
                        target.hurtMarked = true;
                    });
                }
                return TaskState.SUCCESS;
            }, TaskType.AFTER_STANDING, 1));
        }

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
