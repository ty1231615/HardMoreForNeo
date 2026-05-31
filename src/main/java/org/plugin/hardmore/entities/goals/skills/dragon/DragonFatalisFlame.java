package org.plugin.hardmore.entities.goals.skills.dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.projectiles.BeamEntity;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.network.packet.FatalisFlameActivePacket;
import org.plugin.hardmore.network.packet.FatalisParticlePacket;
import org.plugin.hardmore.network.packet.ScreenShakePacket;
import org.plugin.hardmore.utility.Progress;

import java.util.List;

public class DragonFatalisFlame extends AbstractSkill {
    private final TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler;
    private final int prepTime;
    private final int graceTime;
    private final int firestormTime;
    private final int rampUpTime;

    private float lockedYaw = 0;
    private Vec3 lockedPos = null;
    private int flameTick = 0;
    private Vec3 perimeterPos = null;
    private double currentPerimeterAngle = 0;
    private boolean losEstablished = false;
    private final List<BeamEntity> activeBeams = new java.util.ArrayList<>();

    public DragonFatalisFlame(Mob self, double probability, int activeTime, int additionCooltime, 
                              int prepTime, int graceTime, int firestormTime, int rampUpTime,
                              TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.prepTime = prepTime;
        this.graceTime = graceTime;
        this.firestormTime = firestormTime;
        this.rampUpTime = rampUpTime;
    }

    @Override
    public void start() {
        if (!(this.self instanceof EnderDragon dragon)) return;

        boolean isEnraged = DragonBreathUtility.isEnraged(dragon);
        // 発射フェーズを短縮 (通常時を短く、強化時も相対的に短く)
        int effectiveFirestormTime = isEnraged ? (int)(firestormTime * 1.0) : (int)(firestormTime * 0.7);
        // 猶予時間（溜め）を2秒（40tick）短縮
        int effectiveGraceTime = Math.max(20, graceTime - 40);
        // ランプアップ（威力が最大に達するまでの時間）をさらに2秒（40tick）短縮
        int effectiveRampUpTime = Math.max(20, (int)(rampUpTime * 0.6) - 40);

        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        
        this.ticking = true;
        this.flameTick = 0;
        this.losEstablished = false;
        this.lockedPos = null;
        this.activeBeams.clear();
        
        this.currentPerimeterAngle = dragon.level().getRandom().nextDouble() * Math.PI * 2;
        this.perimeterPos = new Vec3(Math.cos(currentPerimeterAngle) * 100, 110, Math.sin(currentPerimeterAngle) * 100);

        TaskLine<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> line = new TaskLine<>();

        AABB announceArea = dragon.getBoundingBox().inflate(500.0);
        List<Player> nearbyPlayers = dragon.level().getEntitiesOfClass(Player.class, announceArea);

        // Phase 1: Announce
        line.addTask(new FrameTask<>(opt -> {
            if (dragon.level() instanceof ServerLevel world) {
                world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 15.0F, 0.5F);
                
                for (Player player : nearbyPlayers) {
                    String msg = "§6§lエンダードラゴンが外周へ移動しブレスを準備しています！！ 壁に隠れてください！";
                    player.displayClientMessage(Component.literal(msg), true);
                }
                
                int totalEffectDuration = prepTime + effectiveGraceTime + effectiveFirestormTime + 50;
                PacketDistributor.sendToAllPlayers(new FatalisFlameActivePacket(true, totalEffectDuration, 0));
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // Phase 2: Move to Perimeter
        FrameTask<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> moveTask = new FrameTask<>(opt -> {
            Vec3 currentPos = dragon.position();
            if (currentPos.distanceTo(perimeterPos) > 15.0) {
                Vec3 dir = perimeterPos.subtract(currentPos).normalize();
                dragon.setDeltaMovement(dir.scale(3.0));
                float targetYaw = (float) (Mth.atan2(dir.z, dir.x) * (180 / Math.PI)) - 90;
                dragon.setYRot(targetYaw);
                dragon.setYHeadRot(targetYaw);
                dragon.hurtMarked = true;
                return TaskState.REPEAT;
            }
            dragon.setDeltaMovement(Vec3.ZERO);
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0);
        moveTask.setRepeat(new Progress(0, prepTime, 1));
        line.addTask(moveTask);

        // Phase 3: Grace Period & LOS Search
        FrameTask<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> graceTask = new FrameTask<>(opt -> {
            LivingEntity target = dragon.getTarget();
            Vec3 mouthPos = DragonBreathUtility.getMouthPosition(dragon);

            if (!losEstablished && target != null) {
                Vec3 pPos = target.getEyePosition();
                HitResult hit = dragon.level().clip(new ClipContext(mouthPos, pPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                
                if (hit.getType() == HitResult.Type.BLOCK) {
                    currentPerimeterAngle += 0.05;
                    perimeterPos = new Vec3(Mth.cos((float)currentPerimeterAngle) * 100, 110, Math.sin(currentPerimeterAngle) * 100);
                    dragon.setPos(perimeterPos.x, perimeterPos.y, perimeterPos.z);
                    
                    Vec3 toCenter = new Vec3(0, perimeterPos.y, 0).subtract(perimeterPos).normalize();
                    lockedYaw = (float) (Math.atan2(toCenter.z, toCenter.x) * (180 / Math.PI)) + 90;
                    dragon.setYRot(lockedYaw);
                    dragon.setYHeadRot(lockedYaw);
                } else {
                    losEstablished = true;
                }
            }

            if (losEstablished && target != null) {
                Vec3 toTarget = target.position().subtract(dragon.position()).normalize();
                lockedYaw = (float) (Mth.atan2(toTarget.z, toTarget.x) * (180 / Math.PI)) + 90;
                dragon.setYRot(lockedYaw);
                dragon.setYHeadRot(lockedYaw);
                dragon.setDeltaMovement(Vec3.ZERO);
            } else {
                dragon.setYRot(lockedYaw);
                dragon.setYHeadRot(lockedYaw);
                dragon.setDeltaMovement(Vec3.ZERO);
            }
            
            dragon.setXRot(30.0F);

            if (dragon.tickCount % 20 == 0) {
                int ticksPassedInGrace = flameTick - prepTime;
                int remaining = (effectiveGraceTime - ticksPassedInGrace) / 20;
                if (remaining > 0 && remaining <= 5 && dragon.level() instanceof ServerLevel world) {
                    world.playSound(null, 0, 100, 0, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.HOSTILE, 5.0F, 0.5F);
                    
                    for (Player player : nearbyPlayers) {
                        player.displayClientMessage(Component.literal("§c§lブレス発動まで... " + remaining), true);
                    }
                }
            }
            flameTick++;
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        graceTask.setRepeat(new Progress(0, effectiveGraceTime, 1));
        line.addTask(graceTask);

        // Phase 4: Firestorm
        FrameTask<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> flameTask = new FrameTask<>(opt -> {
            int maxTotalTicks = prepTime + effectiveGraceTime + effectiveFirestormTime;
            if (flameTick >= maxTotalTicks + 1000) flameTick = prepTime + effectiveGraceTime; // 安全策
            
            // 攻撃開始時の位置を固定
            if (lockedPos == null) {
                lockedPos = dragon.position();
            }
            dragon.setPos(lockedPos.x, lockedPos.y, lockedPos.z);
            dragon.setDeltaMovement(Vec3.ZERO);
            
            dragon.setYRot(lockedYaw);
            dragon.setYHeadRot(lockedYaw);
            dragon.setXRot(45.0F); 
            dragon.hurtMarked = true;

            int ticksInFlame = flameTick - (prepTime + effectiveGraceTime);
            float intensity = Math.min(1.0F, (float) Math.max(0, ticksInFlame) / (float) effectiveRampUpTime); 
            
            boolean isTrueMaxIntensity = isEnraged && ticksInFlame >= (effectiveRampUpTime + 20);
            boolean isSoulPhase = intensity > 0.7F || isTrueMaxIntensity;
            
            float damageScale;
            if (isTrueMaxIntensity) {
                int overTicks = ticksInFlame - (effectiveRampUpTime + 20);
                damageScale = 45.0F + (overTicks / 10.0F) * 15.0F; // 威力の立ち上がりを早く
            } else {
                damageScale = (float) Math.pow(intensity, 2) * 40.0F + 5.0F; 
            }

            if (dragon.level() instanceof ServerLevel world) {
                Vec3 mouthPos = DragonBreathUtility.getMouthPosition(dragon);
                Vec3 lookOrig = dragon.getLookAngle();
                Vec3 baseLook = new Vec3(-lookOrig.x, lookOrig.y, -lookOrig.z);
                
                // ブレスの「揺らぎ」を表現するためのジッター
                double jitterStrength = isTrueMaxIntensity ? 0.08 : 0.03;
                Vec3 look = baseLook.add(
                    (world.random.nextDouble() - 0.5) * jitterStrength,
                    (world.random.nextDouble() - 0.5) * jitterStrength,
                    (world.random.nextDouble() - 0.5) * jitterStrength
                ).normalize();

                // 1. ビームによる芯の表現 (細くし、噴射の核としてのみ使用)
                BeamEntity coreBeam;
                if (activeBeams.isEmpty()) {
                    coreBeam = new BeamEntity(ModEntities.BEAM.get(), world);
                    coreBeam.setLifeTime(effectiveFirestormTime + 20);
                    activeBeams.add(coreBeam);
                    world.addFreshEntity(coreBeam);
                } else {
                    coreBeam = activeBeams.get(0);
                }
                
                coreBeam.setPos(mouthPos.x, mouthPos.y, mouthPos.z);
                
                // 火力に応じたグラデーション計算
                // 初期(0.0)は橙色、最大(1.0)は鮮やかな青
                float r = Mth.lerp(intensity, 1.0F, 0.4F);
                float g = Mth.lerp(intensity, 0.4F, 0.8F);
                float b = Mth.lerp(intensity, 0.0F, 1.0F);
                coreBeam.setBeamColor(r, g, b);
                
                // 半径を大幅に縮小 (0.3 ~ 0.8程度) し、常に激しく変動させる
                float targetRadius = (0.4F * intensity + 0.2F);
                float radiusJitter = (float) world.random.nextDouble() * 0.3F;
                coreBeam.setRadius(targetRadius + radiusJitter);

                // 最高火力時はグローを最大化し、境界をぼかす
                if (isTrueMaxIntensity) {
                    coreBeam.setGlow(3.0F + (float) world.random.nextDouble() * 4.0F);
                } else {
                    coreBeam.setGlow(1.5F + intensity * 2.0F);
                }

                HitResult groundHit = world.clip(new ClipContext(mouthPos, mouthPos.add(look.scale(256)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                Vec3 impactPos = groundHit.getLocation();
                coreBeam.setTargetPos(impactPos);

                // 2. 滝のようなパーティクル演出 (Firefall)
                // メインビームのクオリティを維持。スプラッシュとのリソース配分を調整。
                int segments = isTrueMaxIntensity ? 12 : 6;
                for (int i = 0; i < segments; i++) {
                    double dist = (i + world.random.nextDouble()) * (200.0 / segments);
                    if (dist > 160.0) continue;
                    Vec3 beamPoint = mouthPos.add(look.scale(dist));
                    
                    float fireIntensity = isTrueMaxIntensity ? 4.0F : 2.5F;
                    DragonBreathUtility.spawnFirefallParticles(world, beamPoint, look, fireIntensity, isSoulPhase);
                }

                if (groundHit.getType() == HitResult.Type.BLOCK) {
                    Vec3 splashDir = look.multiply(1, 0, 1).normalize();
                    
                    // 溶けているような演出 (壁が熱で解けていく視覚効果)
                    if (dragon.tickCount % 2 == 0) {
                        DragonBreathUtility.sendForcedParticles(world, ParticleTypes.LAVA, impactPos.x, impactPos.y, impactPos.z, 10, 0.2, 0.2, 0.2, 0.15);
                        DragonBreathUtility.sendForcedParticles(world, ParticleTypes.DRIPPING_LAVA, impactPos.x, impactPos.y, impactPos.z, 5, 0.1, 0.1, 0.1, 0.0);
                        DragonBreathUtility.sendForcedParticles(world, ParticleTypes.LARGE_SMOKE, impactPos.x, impactPos.y, impactPos.z, 6, 0.3, 0.3, 0.3, 0.05);
                        
                        if (dragon.tickCount % 10 == 0) {
                            world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 2.0F, 0.4F + world.random.nextFloat() * 0.4F);
                        }
                    }

                    // パーティクル量を調整: 強化後はスプラッシュを大幅に強化
                    int packetCount = (int)(intensity * 6 + 6);
                    if (isTrueMaxIntensity) packetCount *= 4; // 2倍から4倍へ増加
                    
                    // 直撃地点の爆発演出はループ外で1回だけ行う（負荷軽減とスプラッシュへのリソース割当）
                    if (isTrueMaxIntensity && dragon.tickCount % 2 == 0) {
                        DragonBreathUtility.spawnFancyExplosion(world, impactPos.add(0, 1, 0), 1.2, isSoulPhase);
                    } else if (dragon.tickCount % 4 == 0) {
                        DragonBreathUtility.spawnFancyExplosion(world, impactPos.add(0, 0.5, 0), 0.5, isSoulPhase);
                    }

                    // 扇状スプラッシュの広がり (1.5π = 270度近い超広角)
                    double maxSplashRange = 40.0 + (intensity * 150.0);
                    for (int i = 0; i < packetCount; i++) {
                        double fanAngle = (world.random.nextDouble() - 0.5) * Math.PI * 1.5; 
                        
                        // 当たり判定の限界 (maxSplashRange) に合わせて飛距離を精密に調整
                        double distanceRatio = 0.3 + world.random.nextDouble() * 0.7; // 手前〜奥までカバー
                        double requiredVelocity = (maxSplashRange * distanceRatio) / 25.0;
                        double spreadSpeed = requiredVelocity / 4.75;
                        
                        double vx = (splashDir.x * Mth.cos((float)fanAngle) - splashDir.z * Mth.sin((float)fanAngle)) * spreadSpeed;
                        double vz = (splashDir.x * Math.sin((float)fanAngle) + splashDir.z * Mth.cos((float)fanAngle)) * spreadSpeed;
                        
                        // 1. 地面を這う業火の怒涛 (スプラッシュ)
                        PacketDistributor.sendToAllPlayers(new FatalisParticlePacket(
                            impactPos.x, impactPos.y + 0.2, impactPos.z, 
                            vx, 0.02, vz, 1, isSoulPhase, 3.5F, intensity)); // 密度を3.0から3.5へ微増

                        // 2. 天を衝く炎の壁
                        if (i % 2 == 0) { // 壁の生成頻度を調整してスプラッシュを際立たせる
                            for (int yOff = 0; yOff < 4; yOff++) { // 高さを6から4へ
                                double verticalLift = 0.3 + world.random.nextDouble() * 1.0;
                                Vec3 splashPoint = impactPos.add(vx * 0.4 * yOff, yOff * 0.7, vz * 0.4 * yOff);
                                DragonBreathUtility.spawnFirefallParticles(world, splashPoint, new Vec3(vx, 0, vz).normalize(), intensity * 1.0F, isSoulPhase);
                            }
                        }

                        // 3. 全方位への衝撃波パルス (頻度を大幅に削減)
                        if (i % 20 == 0) {
                            DragonBreathUtility.sendForcedParticles(world, ParticleTypes.SONIC_BOOM, 
                                impactPos.x + vx * 0.5, impactPos.y + 1, impactPos.z + vz * 0.5, 1, 0, 0, 0, 0);
                        }
                    }

                    if (dragon.tickCount % 1 == 0) {
                        // 着弾地点がターゲットより高い場合、破壊を加速させる（壁抜き防止対策）
                        double heightPenaltyMultiplier = 1.0;
                        LivingEntity flameTarget = dragon.getTarget();
                        boolean shouldMeltThrough = false;
                        if (flameTarget != null && impactPos.y > flameTarget.getY() + 1.0) {
                            heightPenaltyMultiplier = 1.0 + Math.min(3.0, (impactPos.y - flameTarget.getY()) * 0.2);
                            shouldMeltThrough = true;
                        }

                        // 奥義の範囲に合わせてブロック破壊も拡張
                        double destructRange = 20.0 + (intensity * 65.0); 
                        int baseLoopCount = 50;
                        int loopCount = (int)(baseLoopCount * heightPenaltyMultiplier);

                        // 着弾地点の少し手前（3ブロック分）を起点にすることで、直撃箇所を確実に含める
                        Vec3 destructBase = impactPos.subtract(look.scale(3.0));

                        for (int i = 0; i < loopCount; i++) {
                            double angleOff = (world.random.nextDouble() - 0.5) * Math.PI * 1.2;
                            // 距離の開始を -3.0 にすることで、destructBase から見て impactPos 周辺をカバーする
                            double distOff = -3.0 + world.random.nextDouble() * (destructRange + 3.0);
                            double bx = destructBase.x + (splashDir.x * Mth.cos((float)angleOff) - splashDir.z * Mth.sin((float)angleOff)) * distOff;
                            double bz = destructBase.z + (splashDir.x * Math.sin((float)angleOff) + splashDir.z * Mth.cos((float)angleOff)) * distOff;
                            
                            for (int yOff = -1; yOff <= 5; yOff++) {
                                double targetY = impactPos.y + yOff;
                                BlockPos p = BlockPos.containing(bx, targetY, bz);
                                double baseChance = (0.4 * intensity + 0.1) * heightPenaltyMultiplier;
                                
                                // 地面がぼこぼこになるのを防ぐため、足元(yOff < 0)はターゲットが下にいない限り破壊しない
                                // また、ターゲットの足元と同じ高さ（ターゲットのY座標付近）の場合は破壊を抑制する
                                boolean isAtTargetFootLevel = flameTarget != null && Math.abs(targetY - flameTarget.getY()) < 1.0;
                                
                                boolean canDestroy = (yOff >= 0 && yOff <= 3) || (shouldMeltThrough && yOff < 0);
                                
                                // ターゲットの足元レベルなら、たとえ壁を溶かす判定(yOff 0~3)であっても、
                                // 地面を削りすぎないように破壊を抑制する（ただし、ターゲットが明らかに低い位置にいる場合は shouldMeltThrough が true になり貫通を優先する）
                                if (isAtTargetFootLevel && !shouldMeltThrough) {
                                    canDestroy = false;
                                }
                                
                                if (canDestroy) {
                                    DragonBreathUtility.applyEnvironmentEffect(world, p, dragon, isSoulPhase, baseChance, true, true);
                                } else {
                                    // 破壊はしないが、表面を変質（Netherrack化など）させる処理だけは行い、視覚的な影響は残す
                                    DragonBreathUtility.applyEnvironmentEffect(world, p, dragon, isSoulPhase, baseChance, false, false);
                                }
                            }
                        }
                    }
                }

                DamageSource ds = world.damageSources().mobAttack(dragon);
                AABB searchArea = dragon.getBoundingBox().inflate(300.0);
                List<LivingEntity> allVictims = world.getEntitiesOfClass(LivingEntity.class, searchArea);

                for (LivingEntity victim : allVictims) {
                    if (victim == dragon) continue;
                    Vec3 vPos = victim.position();
                    Vec3 toVictim = vPos.subtract(mouthPos);
                    double projection = toVictim.dot(look);
                    Vec3 nearestPointOnBeam = mouthPos.add(look.scale(Mth.clamp((float)projection, 0, (float)impactPos.distanceTo(mouthPos))));
                    double distToBeam = vPos.distanceTo(nearestPointOnBeam);

                    if (distToBeam < 6.0) {
                        victim.hurt(ds, damageScale * 1.8F);
                        victim.setRemainingFireTicks(250);
                        if (victim instanceof Player p) p.displayClientMessage(Component.literal("§4§lブレスの直撃を受けている！！"), true);
                        continue; 
                    }

                    Vec3 toVictimFromImpact = vPos.subtract(impactPos);
                    double distFromImpact = toVictimFromImpact.length();
                    double dot = toVictimFromImpact.normalize().dot(look.multiply(1, 0, 1).normalize());
                    boolean inFan = dot > -0.2; // 270度近い範囲
                    double maxSplashRange = 40.0 + (intensity * 150.0);

                    // 高さ判定の拡張: impactPos.y から 12ブロック上まで当たり判定を広げる
                    double yDiff = vPos.y - impactPos.y;
                    boolean inVerticalRange = yDiff >= -3.0 && yDiff <= 12.0;

                    if (distFromImpact < maxSplashRange && inFan && inVerticalRange) {
                        HitResult losHit = world.clip(new ClipContext(mouthPos, victim.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                        if (losHit.getType() == HitResult.Type.BLOCK) {
                            victim.hurt(ds, 0.5F); 
                        } else {
                            if (victim instanceof Player p && p.isBlocking()) {
                                victim.hurt(ds, damageScale * 0.4F);
                                p.displayClientMessage(Component.literal("§e§l熱気が盾を突き抜けてくる...！"), true);
                            } else {
                                victim.hurt(ds, damageScale);
                            }
                            victim.setRemainingFireTicks(100);
                            if (victim instanceof ServerPlayer serverPlayer) {
                                PacketDistributor.sendToPlayer(serverPlayer, new ScreenShakePacket(intensity * 6.0f + (isTrueMaxIntensity ? 4.0f : 1.0f), 15));
                            }
                        }
                    }

                    // 強制接地メカニズム: 業火の熱気で上昇を封じる
                    if (victim instanceof Player p) {
                        // エリトラ飛行やクリエイティブ飛行を強制解除（一時的）
                        if (p.isFallFlying()) p.stopFallFlying();
                        if (p.getAbilities().flying && !p.isCreative()) p.getAbilities().flying = false;
                        
                        // 地面から5マス以上浮いている場合、強烈な下方引力を与える
                        BlockPos groundPos = world.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.blockPosition());
                        if (p.getY() > groundPos.getY() + 5.0) {
                            double pullStrength = 1.5 + intensity * 1.5;
                            p.setDeltaMovement(p.getDeltaMovement().add(0, -pullStrength, 0));
                            p.hurtMarked = true;
                            if (dragon.tickCount % 20 == 0) {
                                p.displayClientMessage(Component.literal("§c§l強烈な上昇気流と熱気で浮き上がれない！！"), true);
                            }
                        }
                    }
                }

                if (dragon.tickCount % 5 == 0) {
                    // 着弾地点の音を威力に応じて変化させる
                    float basePitch = 0.5F + intensity * 0.5F;
                    float jitter = (world.random.nextFloat() - 0.5F) * 0.2F;
                    float finalPitch = Math.max(0.1F, basePitch + jitter);

                    if (intensity < 0.6F) {
                        // 低威力時: 炎と溶岩の音
                        world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.FIRE_AMBIENT, SoundSource.HOSTILE, 10.0F, finalPitch);
                        world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 5.0F, finalPitch + 0.5F);
                    } else if (!isTrueMaxIntensity) {
                        // 中威力時: 激しい炎と小規模な爆発
                        world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 12.0F, finalPitch - 0.2F);
                        world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.GHAST_SHOOT, SoundSource.HOSTILE, 8.0F, finalPitch);
                    } else {
                        // 最高火力時: 禍々しい音（ウォーデンの衝撃波、ドラゴンの唸り、深い爆発）
                        world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 15.0F, 0.4F + jitter);
                        world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 10.0F, 0.5F + jitter);
                        world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 20.0F, 0.1F + world.random.nextFloat() * 0.2F);
                    }

                    // ドラゴン本体からの音
                    float breathPitch = 0.4F + intensity * 0.6F;
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), 
                        isTrueMaxIntensity ? SoundEvents.ENDER_DRAGON_AMBIENT : (isSoulPhase ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.BREEZE_HURT),
                        SoundSource.HOSTILE, 15.0F, breathPitch);
                }
            }
            flameTick++;
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        flameTask.setRepeat(new Progress(0, effectiveFirestormTime, 1));
        line.addTask(flameTask);

        // Phase 5: End
        line.addTask(new FrameTask<>(opt -> {
            for (BeamEntity beam : activeBeams) {
                if (beam.isAlive()) beam.discard();
            }
            activeBeams.clear();
            
            this.ticking = false;
            dragon.getPhaseManager().setPhase(EnderDragonPhase.TAKEOFF);
            PacketDistributor.sendToAllPlayers(new FatalisFlameActivePacket(false, 0, 0));
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
