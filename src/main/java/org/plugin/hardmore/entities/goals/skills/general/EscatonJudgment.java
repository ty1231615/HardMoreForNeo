package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.network.packet.ScreenShakePacket;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.Progress;

@EventBusSubscriber(modid = Hardmore.MODID)
public class EscatonJudgment<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;
    private static final String DAMAGE_TAG = "hardmore_escaton_damage";
    private static final String ACTIVE_TAG = "hardmore_escaton_active";
    private static final String WEAKENED_TAG = "hardmore_escaton_weakened";

    public EscatonJudgment(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        Mob entity = this.self;
        if (entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
            // HOVERING に修正
            dragon.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        }
        
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. チャージフェーズ (20秒 = 400tick)
        FrameTask<Option, TaskState> chargeTask = new FrameTask<>(opt -> {
            if (entity != null && entity.level() instanceof ServerLevel world) {
                if (!entity.getPersistentData().contains(ACTIVE_TAG)) {
                    entity.getPersistentData().putBoolean(ACTIVE_TAG, true);
                    entity.getPersistentData().putFloat(DAMAGE_TAG, 0.0F);
                    entity.getPersistentData().putBoolean(WEAKENED_TAG, false);
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0F, 0.5F);
                    for (Player player : world.players()) {
                        player.displayClientMessage(Component.literal("§d§l強力な力を感じます... §f攻撃してエンダードラゴンを抑制してください！"), true);
                    }
                }

                // 真ん中（0, 80, 0）に戻る
                Vec3 targetPos = new Vec3(0, 80, 0);
                Vec3 currentPos = entity.position();
                if (currentPos.distanceTo(targetPos) > 5.0) {
                    Vec3 dir = targetPos.subtract(currentPos).normalize();
                    entity.setDeltaMovement(dir.scale(0.8));
                    entity.setYRot((float) (Math.atan2(dir.z, dir.x) * (180 / Math.PI)) - 90);
                    entity.hurtMarked = true;
                } else {
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.hurtMarked = true;
                }

                // 範囲内の全プレイヤーに画面揺らし演出
                for (Player player : world.players()) {
                    if (player.distanceTo(entity) < 64.0) {
                        double shakeIntensity = 0.02;
                        player.setDeltaMovement(player.getDeltaMovement().add(
                            (world.random.nextDouble() - 0.5) * shakeIntensity,
                            (world.random.nextDouble() - 0.5) * shakeIntensity,
                            (world.random.nextDouble() - 0.5) * shakeIntensity
                        ));
                        player.hurtMarked = true;
                    }
                }

                // チャージ演出
                double time = (double) entity.tickCount * 0.2;
                for (int i = 0; i < 5; i++) {
                    double angle = time + (i * (Math.PI * 2 / 5));
                    double dx = Math.cos(angle) * 10.0;
                    double dz = Math.sin(angle) * 10.0;
                    world.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX() + dx, entity.getY() + 2.0, entity.getZ() + dz, 10, 0.1, 2.0, 0.1, 0.1);
                    world.sendParticles(ParticleTypes.DRAGON_BREATH, entity.getX() + dx, entity.getY() + 2.0, entity.getZ() + dz, 5, 0.1, 0.1, 0.1, 0.05);
                }
                world.sendParticles(ParticleTypes.GLOW, entity.getX(), entity.getY() + 2.0, entity.getZ(), 40, 5.0, 5.0, 5.0, 0.0);
                world.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 2.0, entity.getZ(), 10, 10.0, 10.0, 10.0, 0.0);
                
                if (entity.tickCount % 20 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 5.0F, 0.5F);
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_EYE_DEATH, SoundSource.HOSTILE, 3.0F, 0.5F);
                }

                // 抑制成功チェック (100ダメージ以上で抑制)
                float currentDamage = entity.getPersistentData().getFloat(DAMAGE_TAG);
                if (!entity.getPersistentData().getBoolean(WEAKENED_TAG) && currentDamage >= 100.0F) {
                    entity.getPersistentData().putBoolean(WEAKENED_TAG, true);
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_DRAGON_HURT, SoundSource.HOSTILE, 5.0F, 1.5F);
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0F, 0.1F);
                    for (Player player : world.players()) {
                        player.displayClientMessage(Component.literal("§b§lドラゴンを抑制しました！"), true);
                    }
                    world.sendParticles(ParticleTypes.FLASH, entity.getX(), entity.getY() + 2.0, entity.getZ(), 100, 2.0, 2.0, 2.0, 0.1);
                    world.sendParticles(ParticleTypes.SONIC_BOOM, entity.getX(), entity.getY() + 2.0, entity.getZ(), 5, 0.0, 0.0, 0.0, 0.0);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        chargeTask.setRepeat(new Progress(0, 400, 1));
        line.addTask(chargeTask);

        // 2. ジャッジメントフェーズ (5秒 = 100tick)
        FrameTask<Option, TaskState> judgmentTask = new FrameTask<>(opt -> {
            if (entity != null && entity.level() instanceof ServerLevel world) {
                boolean weakened = entity.getPersistentData().getBoolean(WEAKENED_TAG);
                float damagePerTick = weakened ? 1.0F : 15.0F; // 抑制時は合計100ダメ、未抑制時は合計1500ダメ（即死級）

                // 非常に大量のパーティクル演出
                world.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY() + 2.0, entity.getZ(), 60, 0, 0, 0, 10);
                world.sendParticles(ParticleTypes.GLOW, entity.getX(), entity.getY() + 2.0, entity.getZ(), 100, 10.0, 10.0, 10.0, 0.1);
                world.sendParticles(ParticleTypes.DRAGON_BREATH, entity.getX(), entity.getY() + 2.0, entity.getZ(), 150, 3.0, 3.0, 3.0, 6);
                world.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 2.0, entity.getZ(), 200, 0.0, 0.0, 0.0, 5);

                if (entity.tickCount % 5 == 0) {
                    world.sendParticles(ParticleTypes.SONIC_BOOM, entity.getX(), entity.getY() + 2.0, entity.getZ(), 15, 30.0, 10.0, 30.0, 0.1);
                }
                
                // 巨大な光の柱
                for (int h = 0; h < 100; h += 2) {
                    world.sendParticles(ParticleTypes.WITCH, entity.getX(), entity.getY() + h, entity.getZ(), 30, 3.0, 1.0, 3.0, 0.1);
                    if (!weakened) {
                        world.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY() + h, entity.getZ(), 20, 8.0, 1.0, 8.0, 0.3);
                    }
                }

                world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY(), entity.getZ(), 300, 60.0, 5.0, 60.0, 0.8);
                
                if (entity.tickCount % 5 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 10.0F, 0.5F);
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 10.0F, 0.5F);
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 10.0F, 0.1F);
                }

                // 範囲内の全プレイヤーにダメージ & 強力な画面揺らし & 斥力演出
                for (Player player : world.players()) {
                    if (player.distanceTo(entity) < 128.0) {
                        player.hurt(world.damageSources().mobAttack(entity), damagePerTick);
                        
                        // sendToPlayer に修正
                        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                            PacketDistributor.sendToPlayer(serverPlayer, new ScreenShakePacket(weakened ? 0.5f : 3.0f, 10));
                        }

                        // 斥力演出（外側に向かって少しずつ押し出す）
                        Vec3 pushDir = player.position().subtract(entity.position()).normalize().scale(weakened ? 0.05 : 0.3);
                        player.setDeltaMovement(player.getDeltaMovement().add(pushDir.x, 0.0, pushDir.z));
                        player.hurtMarked = true;

                        // 強力な画面揺らし演出 (抑制失敗時はより激しく)
                        double shakeIntensity = weakened ? 0.05 : 0.2;
                        player.setDeltaMovement(player.getDeltaMovement().add(
                            (world.random.nextDouble() - 0.5) * shakeIntensity,
                            (world.random.nextDouble() - 0.5) * shakeIntensity,
                            (world.random.nextDouble() - 0.5) * shakeIntensity
                        ));

                        // 画面を揺らす代わりのパーティクル
                        world.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                        if (!weakened) {
                            world.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.5, 0.5, 0.1);
                        }
                    }
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        judgmentTask.setRepeat(new Progress(0, 100, 1));
        line.addTask(judgmentTask);

        // 3. 終了処理
        line.addTask(new FrameTask<>(opt -> {
            if (entity != null && entity.level() instanceof ServerLevel world) {
                entity.getPersistentData().remove(ACTIVE_TAG);
                entity.getPersistentData().remove(DAMAGE_TAG);
                entity.getPersistentData().remove(WEAKENED_TAG);
                
                // 発動終了後に動き出すきっかけを作る
                entity.setDeltaMovement(0, 0.5, 0); // 少し上に浮かせる
                entity.hurtMarked = true;
                if (entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
                    dragon.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF);
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }

    @SubscribeEvent
    public static void onDragonDamaged(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof Mob dragon && dragon.getPersistentData().getBoolean(ACTIVE_TAG)) {
            float potentialDamage = event.getOriginalDamage(); // 軽減前のダメージを取得
            float currentDamage = dragon.getPersistentData().getFloat(DAMAGE_TAG);
            dragon.getPersistentData().putFloat(DAMAGE_TAG, currentDamage + potentialDamage);
        }
    }
}
