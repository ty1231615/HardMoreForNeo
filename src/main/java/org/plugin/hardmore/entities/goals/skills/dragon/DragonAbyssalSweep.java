package org.plugin.hardmore.entities.goals.skills.dragon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.network.packet.AoeEffectPacket;
import org.plugin.hardmore.network.packet.DragonPositionSyncPacket;
import org.plugin.hardmore.utility.Progress;

import java.util.List;

public class DragonAbyssalSweep<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double sweepRange;
    private Vec3 chargeDir = null;
    private Vec3 lockedTargetPos = null;

    public DragonAbyssalSweep(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double sweepRange, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime, activationRange);
        this.handler = handler;
        this.sweepRange = sweepRange;
    }

    @Override
    public void start() {
        if (!(this.self instanceof EnderDragon dragon)) return;
        
        LivingEntity target = dragon.getTarget();
        if (target == null) return;

        // スキル開始時に一度だけフェーズを固定
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);

        // スキル開始時にターゲットの座標を固定
        this.lockedTargetPos = target.position();
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        AABB announceArea = dragon.getBoundingBox().inflate(500.0);
        List<Player> nearbyPlayers = dragon.level().getEntitiesOfClass(Player.class, announceArea);

        // Phase 1: Telegraph (溜め動作 & AOE表示)
        FrameTask<Option, TaskState> telegraphTask = new FrameTask<>(opt -> {
            // 固定された座標の方を向く
            Vec3 toTarget = lockedTargetPos.subtract(dragon.position()).normalize();
            dragon.setYRot((float) (Math.atan2(toTarget.z, toTarget.x) * (180 / Math.PI)) + 90);
            dragon.setDeltaMovement(dragon.getDeltaMovement().scale(0.5)); // 減速

            if (dragon.level() instanceof ServerLevel world) {
                // AOEインジケーター（突進経路に沿って表示）
                Vec3 start = dragon.position();
                Vec3 fullDir = lockedTargetPos.subtract(start);
                Vec3 end = start.add(fullDir.normalize().scale(60.0));
                PacketDistributor.sendToAllPlayers(new AoeEffectPacket(start.x, start.y, start.z, end.x, end.y, end.z, 0, 3.0f, 0.0f, 10, 0x77FF0000));

                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.REVERSE_PORTAL, dragon.getX(), dragon.getY() + 2.0, dragon.getZ(), 20, 2, 2, 2, 0.1);
                if (dragon.tickCount % 5 == 0) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3.0F, 1.5F);
                    for (Player player : nearbyPlayers) {
                        String msg = "§6§lエンダードラゴンが突進してきます！盾で防いでください！";
                        player.displayClientMessage(Component.literal(msg), true);
                    }
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        telegraphTask.setRepeat(new Progress(0, 60, 1)); // 3秒溜め
        line.addTask(telegraphTask);

        // Phase 2: Lock direction
        line.addTask(new FrameTask<>(opt -> {
            Vec3 toTarget = lockedTargetPos.subtract(dragon.position());
            chargeDir = toTarget.normalize();
            if (dragon.level() instanceof ServerLevel world) {
                world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 5.0F, 0.8F);
                world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 10.0F, 0.5F);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // Phase 3: Dashing (突進攻撃)
        FrameTask<Option, TaskState> dashTask = new FrameTask<>(opt -> {
            LivingEntity sweepTarget = dragon.getTarget();
            if (sweepTarget == null) return TaskState.SUCCESS;

            // ターゲットの現在の位置に向かって突進方向を更新
            Vec3 currentToTarget = sweepTarget.position().subtract(dragon.position());
            chargeDir = currentToTarget.normalize();

            // 突進速度を少し落とし(2.5)、リアルタイムの位置描画を確実にするために移動ベクトルを設定
            Vec3 movement = chargeDir.scale(2.5);
            dragon.setDeltaMovement(movement);
            
            // 突進方向を向く
            dragon.setYRot((float) (Math.atan2(chargeDir.z, chargeDir.x) * (180 / Math.PI)) + 90);
            dragon.setYHeadRot(dragon.getYRot());
            dragon.hurtMarked = true;

            if (dragon.level() instanceof ServerLevel world) {
                // クライアント側に現在の正確な位置を同期（lerp補間を無効化するため）
                PacketDistributor.sendToAllPlayers(new DragonPositionSyncPacket(
                        dragon.getId(), 
                        dragon.getX(), dragon.getY(), dragon.getZ(), 
                        dragon.getYRot(), dragon.getXRot()
                ));

                // 突進の軌跡パーティクル
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.DRAGON_BREATH, dragon.getX(), dragon.getY() + 1.0, dragon.getZ(), 10, 0.5, 0.5, 0.5, 0.05);
                if (dragon.tickCount % 2 == 0) {
                    DragonBreathUtility.sendForcedParticles(world, ParticleTypes.SONIC_BOOM, dragon.getX(), dragon.getY() + 1.0, dragon.getZ(), 1, 0, 0, 0, 0);
                }
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.SOUL_FIRE_FLAME, dragon.getX(), dragon.getY() + 1.0, dragon.getZ(), 3, 0.3, 0.3, 0.3, 0.05);

                // 周囲のエンティティにダメージ (AOE)
                AABB sweepArea = dragon.getBoundingBox().inflate(sweepRange);
                List<Entity> entities = world.getEntities(dragon, sweepArea);
                boolean blocked = false;

                for (Entity e : entities) {
                    if (e instanceof LivingEntity living && !(e instanceof EnderDragon)) {
                        // 盾で防御しているかチェック
                        if (living instanceof net.minecraft.world.entity.player.Player player && player.isBlocking()) {
                            // 跳ね返し演出
                            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 2.0F, 0.5F);
                            DragonBreathUtility.sendForcedParticles(world, ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.2, 0.2, 0.2, 0.1);
                            
                            // ドラゴンを跳ね返すベクトルを計算
                            Vec3 rebound = dragon.position().subtract(player.position()).normalize().scale(1.5);
                            dragon.setDeltaMovement(rebound.add(0, 0.5, 0));
                            dragon.hurtMarked = true;
                            blocked = true;
                            
                            // プレイヤーへのフィードバック
                            player.displayClientMessage(net.minecraft.network.chat.Component.literal("§b§lABYSSAL SWEEPを弾き返した！"), true);
                        } else {
                            living.hurt(world.damageSources().mobAttack(dragon), 18.0F);
                            // 上に強く跳ね飛ばす
                            living.setDeltaMovement(living.getDeltaMovement().add(0, 1.5, 0));
                            living.hurtMarked = true;
                        }
                    }
                }

                if (blocked) return TaskState.SUCCESS;
            }

            // 何かにぶつかったら終了
            if (dragon.horizontalCollision) {
                return TaskState.SUCCESS;
            }

            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        dashTask.setRepeat(new Progress(0, 40, 1)); // 最大2秒突進
        line.addTask(dashTask);

        // Phase 4: Recovery (急停止)
        line.addTask(new FrameTask<>(opt -> {
            // 突進の勢いを殺す
            dragon.setDeltaMovement(Vec3.ZERO);
            dragon.hurtMarked = true;
            this.ticking = false;
            dragon.getPhaseManager().setPhase(EnderDragonPhase.TAKEOFF);
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
