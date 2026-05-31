package org.plugin.hardmore.entities.goals.skills.dragon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.Progress;

import java.util.List;

public class CometSkill<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;
    private Vec3 diveTarget = null;
    private LivingEntity capturedTarget = null;

    public CometSkill(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        if (!(this.self instanceof EnderDragon dragon)) return;

        // スキル開始時に一度だけフェーズを固定
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);

        // スキル開始時にターゲットを固定して保持（途中で外れるのを防ぐ）
        this.capturedTarget = dragon.getTarget();
        if (this.capturedTarget == null || !this.capturedTarget.isAlive()) {
            this.ticking = false;
            return;
        }

        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        AABB announceArea = dragon.getBoundingBox().inflate(500.0);
        List<Player> nearbyPlayers = dragon.level().getEntitiesOfClass(Player.class, announceArea);

        // Phase 1: Ascend (急上昇)
        FrameTask<Option, TaskState> ascendTask = new FrameTask<>(opt -> {
            // 固定したターゲットより45ブロック高い位置、または絶対高度Y=120まで行ったら上昇終了
            if (dragon.getY() > capturedTarget.getY() + 45.0 || dragon.getY() > 120.0) {
                return TaskState.SUCCESS;
            }

            dragon.setDeltaMovement(0, 1.5, 0); // 高速上昇

            if (dragon.level() instanceof ServerLevel world) {
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.EXPLOSION, dragon.getX(), dragon.getY(), dragon.getZ(), 2, 1, 1, 1, 0.1);
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.DRAGON_BREATH, dragon.getX(), dragon.getY(), dragon.getZ(), 5, 0.5, 0.5, 0.5, 0.1);
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        ascendTask.setRepeat(new Progress(0, 40, 1)); // 最大2秒間上昇
        line.addTask(ascendTask);

        // Phase 2: Circling (高速旋回 & 溜め)
        FrameTask<Option, TaskState> circleTask = new FrameTask<>(opt -> {
            if (capturedTarget == null || !capturedTarget.isAlive()) return TaskState.SUCCESS;

            long worldTime = dragon.level().getGameTime();
            // 半径を大幅に拡大 (200ブロック)
            double radius = 100.0;
            // 広範囲を回るため、角速度を調整
            double angle = worldTime * 0.05; 

            // ターゲット（またはエンドの中央 0,0）の周囲を旋回
            // ここではターゲットを中心に非常に広い円を描く
            double targetX = capturedTarget.getX() + Math.cos(angle) * radius;
            double targetZ = capturedTarget.getZ() + Math.sin(angle) * radius;
            double targetY = capturedTarget.getY() + 40.0; // 視界に入りやすいよう高度を大幅に下げる

            Vec3 nextPos = new Vec3(targetX, targetY, targetZ);
            Vec3 dir = nextPos.subtract(dragon.position()).normalize();
            // 遠距離を高速で移動
            dragon.setDeltaMovement(dir.scale(5.5)); 

            // 進行方向に回転を合わせる
            dragon.setYRot((float) (Math.atan2(dir.z, dir.x) * (180 / Math.PI)) - 90);

            if (worldTime % 20 == 0) {
                for (Player player : nearbyPlayers) {
                    String msg = "§6§lエンダードラゴンの動きに注意してください！";
                    player.displayClientMessage(Component.literal(msg), true);
                }
            }


            if (dragon.level() instanceof ServerLevel world) {
                // 遠くからでも見えるようパーティクルを増量
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.FLAME, dragon.getX(), dragon.getY(), dragon.getZ(), 30, 0.5, 0.5, 0.5, 0.15);
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.DRAGON_BREATH, dragon.getX(), dragon.getY(), dragon.getZ(), 20, 1.0, 1.0, 1.0, 0.2);
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.LARGE_SMOKE, dragon.getX(), dragon.getY(), dragon.getZ(), 5, 0.2, 0.2, 0.2, 0.1);

                if (worldTime % 10 == 0) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 20.0F, 1.5F);
                }
            }

            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        circleTask.setRepeat(new Progress(0, 120, 1)); // 旋回時間を12秒に延長
        line.addTask(circleTask);


        // Phase 3: Lock-on (ターゲット確定)
        line.addTask(new FrameTask<>(opt -> {
            LivingEntity target = opt.TargetSupplier().get();
            if (target != null) {
                diveTarget = target.position();
                if (dragon.level() instanceof ServerLevel world) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 15.0F, 0.5F);
                }
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // Phase 4: Dive (彗星突撃)
        FrameTask<Option, TaskState> diveTask = new FrameTask<>(opt -> {
            if (diveTarget == null) return TaskState.SUCCESS;

            Vec3 currentPos = dragon.position();
            Vec3 dir = diveTarget.subtract(currentPos).normalize();
            
            // 速度を加速させながら突進
            dragon.setDeltaMovement(dir.scale(6.0));

            // 回転を突進方向に向ける
            dragon.setYRot((float) (Math.atan2(dir.z, dir.x) * (180 / Math.PI)) - 90);
            dragon.setXRot((float) (Math.atan2(-dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * (180 / Math.PI)));

            if (dragon.level() instanceof ServerLevel world) {
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.SONIC_BOOM, dragon.getX(), dragon.getY(), dragon.getZ(), 1, 0, 0, 0, 0);
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.FLAME, dragon.getX(), dragon.getY(), dragon.getZ(), 20, 1, 1, 1, 0.5);
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.DRAGON_BREATH, dragon.getX(), dragon.getY(), dragon.getZ(), 15, 0.5, 0.5, 0.5, 0.3);
            }

            // 着弾判定（ターゲットとの距離、または何かに衝突）
            if (currentPos.distanceTo(diveTarget) < 6.0 || dragon.horizontalCollision || dragon.verticalCollision) {
                executeImpact(dragon);
                return TaskState.SUCCESS;
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        diveTask.setRepeat(new Progress(0, 60, 1));
        line.addTask(diveTask);

        this.handler.addTaskLine(line);
    }

    private void executeImpact(EnderDragon dragon) {
        // 着弾時に勢いを完全に殺す（地面へのめり込み防止）
        dragon.setDeltaMovement(Vec3.ZERO);
        dragon.hurtMarked = true; // 速度変更をクライアントに同期

        if (dragon.level() instanceof ServerLevel world) {
            // 大爆発
            world.explode(dragon, dragon.getX(), dragon.getY(), dragon.getZ(), 12.0F, true, net.minecraft.world.level.Level.ExplosionInteraction.MOB);
            
            // ドラゴンブレスの残留（跡を残す）
            AreaEffectCloud cloud = new AreaEffectCloud(world, dragon.getX(), dragon.getY(), dragon.getZ());
            cloud.setOwner(dragon);
            cloud.setParticle(ParticleTypes.DRAGON_BREATH);
            cloud.setRadius(12.0F);
            cloud.setDuration(300); // 15秒間残る
            cloud.setRadiusPerTick(-0.02F);
            world.addFreshEntity(cloud);
            
            world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 10.0F, 0.8F);
        }
        this.ticking = false;
        // 終了後に通常のAI（着陸フェーズなど）に戻るきっかけを作る
        dragon.getPhaseManager().setPhase(EnderDragonPhase.TAKEOFF);
    }
}
