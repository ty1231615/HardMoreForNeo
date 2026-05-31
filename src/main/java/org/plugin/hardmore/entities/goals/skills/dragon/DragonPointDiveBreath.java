package org.plugin.hardmore.entities.goals.skills.dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.ClipContext;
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
import org.plugin.hardmore.network.packet.FatalisParticlePacket;
import org.plugin.hardmore.utility.Progress;

import net.minecraft.world.entity.player.Player;

import java.util.List;

public class DragonPointDiveBreath<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;
    private Vec3 lockedPos = null;
    private int blastTick = 0;
    private Vec3 finalImpactPos = null;
    private BeamEntity beam = null;

    public DragonPointDiveBreath(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        if (!(this.self instanceof EnderDragon dragon)) return;

        LivingEntity target = dragon.getTarget();
        if (target == null) {
            this.ticking = false;
            return;
        }

        this.ticking = true;
        this.lockedPos = null;
        this.blastTick = 0;
        this.finalImpactPos = null;
        this.beam = null;
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);

        TaskLine<Option, TaskState> line = new TaskLine<>();

        boolean isEnraged = DragonBreathUtility.isEnraged(dragon);

        // Phase 1: Positioning (ターゲットの真上に移動 & 警告)
        FrameTask<Option, TaskState> positionTask = new FrameTask<>(opt -> {
            Vec3 targetPos = target.position().add(0, 35, 0);
            Vec3 currentPos = dragon.position();
            
            if (dragon.tickCount % 100 == 0 || this.lockedPos == null) {
                if (dragon.level() instanceof ServerLevel world) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 15.0F, 0.8F);
                    AABB announceArea = dragon.getBoundingBox().inflate(250.0);
                    List<net.minecraft.world.entity.player.Player> nearbyPlayers = world.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, announceArea);
                    for (net.minecraft.world.entity.player.Player player : nearbyPlayers) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.literal("§6§lエンダードラゴンが真上からブレスを構えています！"), true);
                    }
                }
            }

            if (currentPos.distanceTo(targetPos) > 5.0) {
                Vec3 dir = targetPos.subtract(currentPos).normalize();
                dragon.setDeltaMovement(dir.scale(2.5));
                float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180 / Math.PI)) + 90;
                dragon.setYRot(yaw);
                dragon.setYHeadRot(yaw);
                return TaskState.REPEAT;
            }
            
            dragon.setDeltaMovement(Vec3.ZERO);
            this.lockedPos = dragon.position();
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0);
        positionTask.setRepeat(new Progress(0, 100, 1));
        line.addTask(positionTask);

        // Phase 2: Telegraph (2秒間の溜め)
        FrameTask<Option, TaskState> telegraphTask = new FrameTask<>(opt -> {
            if (lockedPos == null) return TaskState.SUCCESS;
            dragon.setPos(lockedPos.x, lockedPos.y, lockedPos.z);
            dragon.setDeltaMovement(Vec3.ZERO);
            dragon.setXRot(90.0F); 

            if (dragon.level() instanceof ServerLevel world) {
                // 溜め演出：口元に吸い込まれるようなパーティクル
                Vec3 mouthPos = DragonBreathUtility.getMouthPosition(dragon);
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.REVERSE_PORTAL, mouthPos.x, mouthPos.y, mouthPos.z, 20, 1.0, 1.0, 1.0, 0.2);
                if (dragon.tickCount % 5 == 0) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 5.0F, 1.2F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        telegraphTask.setRepeat(new Progress(0, 60, 1)); // 60tick = 3秒
        line.addTask(telegraphTask);

        // Phase 3: Concentrated Blast (一点集中・垂直ブレス + 四方への余波)
        FrameTask<Option, TaskState> blastTask = new FrameTask<>(opt -> {
            if (lockedPos == null) return TaskState.SUCCESS;

            dragon.setPos(lockedPos.x, lockedPos.y, lockedPos.z);
            dragon.setDeltaMovement(Vec3.ZERO);
            dragon.setXRot(90.0F); 
            dragon.hurtMarked = true;

            if (dragon.level() instanceof ServerLevel world) {
                Vec3 mouthPos = DragonBreathUtility.getMouthPosition(dragon);
                
                // ブレスの「揺らぎ」を表現するためのジッター (垂直下方向)
                Vec3 baseLook = new Vec3(0, -1, 0);
                double jitterStrength = isEnraged ? 0.05 : 0.02;
                Vec3 look = baseLook.add(
                    (world.random.nextDouble() - 0.5) * jitterStrength,
                    0,
                    (world.random.nextDouble() - 0.5) * jitterStrength
                ).normalize();

                HitResult hit = world.clip(new ClipContext(mouthPos, mouthPos.add(look.scale(128)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                Vec3 impactPos = hit.getLocation();
                this.finalImpactPos = impactPos;

                // 1. BeamEntityによる「芯」の表現
                if (beam == null) {
                    beam = new BeamEntity(ModEntities.BEAM.get(), world);
                    beam.setLifeTime(120);
                    beam.setBeamColor(0.8F, 0.0F, 1.0F); // 紫色
                    world.addFreshEntity(beam);
                }
                
                // 芯は非常に細くし、噴射の核として表現
                float pulse = (float) Math.sin(dragon.tickCount * 0.5F) * 0.1F;
                beam.setRadius(0.4F + pulse);
                beam.setGlow(3.0F + (float)world.random.nextDouble() * 2.0F); // 激しく明滅
                beam.setPos(mouthPos.x, mouthPos.y, mouthPos.z);
                beam.setTargetPos(impactPos);

                // 2. 滝のようなパーティクル演出 (Firefall)
                // 真下に降り注ぐ高密度のエネルギー流
                int segments = isEnraged ? 60 : 30;
                for (int i = 0; i < segments; i++) {
                    double dist = (i + world.random.nextDouble()) * (mouthPos.distanceTo(impactPos) / segments);
                    Vec3 beamPoint = mouthPos.add(look.scale(dist));
                    
                    float fireIntensity = isEnraged ? 3.0F : 1.8F;
                    DragonBreathUtility.spawnFirefallParticles(world, beamPoint, look, fireIntensity, true);
                }

                // 3. 着弾地点と余波の処理
                if (hit.getType() == HitResult.Type.BLOCK) {
                    BlockPos centerPos = BlockPos.containing(impactPos);

                    // A. 全方位への余波 (Shockwave)
                    double waveRadius = (blastTick % 25) * 1.8; 
                    int waveParticles = isEnraged ? 120 : 60;
                    for (int i = 0; i < waveParticles; i++) {
                        double angle = (i * (Math.PI * 2) / waveParticles) + (world.random.nextDouble() * 0.1);
                        double dx = Math.cos(angle) * waveRadius;
                        double dz = Math.sin(angle) * waveRadius;
                        Vec3 pPos = impactPos.add(dx, 0.5, dz);
                        BlockPos ground = world.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(pPos));
                        for(int k=0; k < 2; k++) {
                            PacketDistributor.sendToAllPlayers(new FatalisParticlePacket(
                                pPos.x + (world.random.nextDouble()-0.5)*0.5, ground.getY() + 0.5 + world.random.nextDouble()*0.5, pPos.z + (world.random.nextDouble()-0.5)*0.5, 
                                Math.cos(angle) * 0.8, 0.2, Math.sin(angle) * 0.8, 1, isEnraged, 1.0F, 1.0F));                        }
                        if (i % 5 == 0) {
                            AABB waveArea = new AABB(pPos.x - 2.5, ground.getY() - 1, pPos.z - 2.5, pPos.x + 2.5, ground.getY() + 4, pPos.z + 2.5);
                            world.getEntitiesOfClass(LivingEntity.class, waveArea, e -> e != dragon).forEach(victim -> {
                                net.minecraft.world.damagesource.DamageSource tacticalDs = world.damageSources().mobAttack(dragon);
                                Vec3 vPos = victim.getEyePosition();
                                HitResult losHit = world.clip(new ClipContext(impactPos.add(0, 0.5, 0), vPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                                
                                if (losHit.getType() == HitResult.Type.MISS || (losHit instanceof net.minecraft.world.phys.EntityHitResult eHit && eHit.getEntity() == victim)) {
                                    // 衝撃波のダメージを強化
                                    
                                    // 盾での防御判定を自前で行う
                                    Vec3 toVictim = victim.position().subtract(impactPos).normalize();
                                    Vec3 lookVec = victim.getViewVector(1.0F);
                                    boolean isBlocked = victim.isBlocking() && lookVec.dot(toVictim) < -0.5;

                                    if (isBlocked) {
                                        victim.hurt(tacticalDs, 0.1F); // 盾で防いだ
                                    } else {
                                        victim.hurt(tacticalDs, isEnraged ? 30.0F : 20.0F);
                                        victim.setDeltaMovement(victim.getDeltaMovement().add(Math.cos(angle)*0.5, 0.2, Math.sin(angle)*0.5));
                                    }
                                } else {
                                    victim.hurt(world.damageSources().mobAttack(dragon), 0.5F);
                                }
                                victim.hurtMarked = true;
                            });
                        }
                    }

                    // B. 中心部のブロック変質
                    if (dragon.tickCount % 2 == 0) {
                        for (int x = -4; x <= 4; x++) {
                            for (int z = -4; z <= 4; z++) {
                                for (int y = 0; y <= 2; y++) {
                                    BlockPos p = centerPos.offset(x, y, z);
                                    DragonBreathUtility.applyEnvironmentEffect(world, p, dragon, isEnraged, 0.5);
                                }
                            }
                        }
                    }

                    // C. 中心部の直撃ダメージ
                    AABB damageArea = new AABB(impactPos.x - 5, impactPos.y - 2, impactPos.z - 5, impactPos.x + 5, impactPos.y + 12, impactPos.z + 5);
                    world.getEntitiesOfClass(LivingEntity.class, damageArea, e -> e != dragon).forEach(victim -> {
                        net.minecraft.world.damagesource.DamageSource coreDs = world.damageSources().mobAttack(dragon);
                        Vec3 vPos = victim.getEyePosition();
                        HitResult losHit = world.clip(new ClipContext(impactPos.add(0, 0.5, 0), vPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                        
                        if (losHit.getType() == HitResult.Type.MISS || (losHit instanceof net.minecraft.world.phys.EntityHitResult eHit && eHit.getEntity() == victim)) {
                            // 盾での防御判定
                            Vec3 toVictim = victim.position().subtract(impactPos).normalize();
                            Vec3 lookVec = victim.getViewVector(1.0F);
                            boolean isBlocked = victim.isBlocking() && lookVec.dot(toVictim) < -0.5;

                            if (isBlocked) {
                                victim.hurt(coreDs, 0.1F);
                            } else {
                                // 直撃ダメージを大幅強化
                                victim.hurt(coreDs, isEnraged ? 50.0F : 25.0F);
                            }
                        } else {
                            victim.hurt(world.damageSources().mobAttack(dragon), 2.0F);
                        }
                        victim.setRemainingFireTicks(120);
                    });

                    if (dragon.tickCount % 5 == 0) {
                        world.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 15.0F, 0.4F);
                    }
                }

                if (dragon.tickCount % 5 == 0) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), 
                        isEnraged ? SoundEvents.ENDER_DRAGON_GROWL : SoundEvents.GHAST_SHOOT, 
                        SoundSource.HOSTILE, 20.0F, 0.3F);
                }
            }

            blastTick++;
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        blastTask.setRepeat(new Progress(0, 100, 1)); 
        line.addTask(blastTask);

        // Phase 3: Final Explosion (照射終了時の大爆発)
        line.addTask(new FrameTask<>(opt -> {
            if (beam != null) {
                beam.discard();
                beam = null;
            }

            if (finalImpactPos != null && dragon.level() instanceof ServerLevel world) {
                world.playSound(null, finalImpactPos.x, finalImpactPos.y, finalImpactPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 20.0F, 0.2F);
                // 非常に高い場所からの着弾なので、爆発スケールを大きく設定
                DragonBreathUtility.spawnFancyExplosion(world, finalImpactPos, 2.5, true);
                
                double explosionRadius = isEnraged ? 15.0 : 8.0;
                AABB explosionArea = new AABB(finalImpactPos.x - explosionRadius, finalImpactPos.y - 5, finalImpactPos.z - explosionRadius, finalImpactPos.x + explosionRadius, finalImpactPos.y + 15, finalImpactPos.z + explosionRadius);
                world.getEntitiesOfClass(LivingEntity.class, explosionArea, e -> e != dragon).forEach(victim -> {
                    double dist = victim.position().distanceTo(finalImpactPos);
                    float damage = (float) (isEnraged ? 60.0F * (1.0 - dist/explosionRadius) : 30.0F * (1.0 - dist/explosionRadius));
                    victim.hurt(world.damageSources().mobAttack(dragon), Math.max(5.0F, damage));
                    Vec3 knockback = victim.position().subtract(finalImpactPos).normalize().scale(isEnraged ? 3.0 : 1.5).add(0, 0.8, 0);
                    victim.setDeltaMovement(knockback);
                    victim.hurtMarked = true;
                });

                BlockPos centerPos = BlockPos.containing(finalImpactPos);
                int r = isEnraged ? 6 : 4;
                for (int x = -r; x <= r; x++) {
                    for (int z = -r; z <= r; z++) {
                        for (int y = -1; y <= 3; y++) {
                            if (x*x + z*z <= r*r) {
                                BlockPos p = centerPos.offset(x, y, z);
                                DragonBreathUtility.applyEnvironmentEffect(world, p, dragon, isEnraged, 0.8);
                            }
                        }
                    }
                }
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // Phase 4: Finish
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            dragon.getPhaseManager().setPhase(EnderDragonPhase.TAKEOFF);
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 20));

        this.handler.addTaskLine(line);
    }
}
