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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.Level;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.projectiles.BeamEntity;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.network.packet.FatalisFlameActivePacket;
import org.plugin.hardmore.network.packet.ScreenShakePacket;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 収束し一斉起爆する、究極の回転ブレススキル。
 * 背景色の変化、画面の揺れ、そして最後の大爆発を伴う。
 */
public class DragonCycloneBreath<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;
    private static final Random RANDOM = new Random();
    private final List<BeamEntity> beams = new ArrayList<>();
    private final List<BlockPos> impactPoints = new ArrayList<>();
    private float currentRotation = 0;
    private float convergence = 0; // 0.0 (spread) to 1.0 (converged)

    public DragonCycloneBreath(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        if (!(this.self instanceof EnderDragon dragon)) return;
        LivingEntity target = dragon.getTarget();
        if (target == null) return;

        this.ticking = true;
        this.currentRotation = RANDOM.nextFloat() * 360.0F;
        this.convergence = 0;
        this.beams.clear();
        this.impactPoints.clear();
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);

        TaskLine<Option, TaskState> line = new TaskLine<>();

        boolean isEnraged = DragonBreathUtility.isEnraged(dragon);
        int duration = isEnraged ? 160 : 100;
        
        // ターゲットの上空50ブロックを基準点とする
        final Vec3 centerPos = target.position().add(0, 80, 0);

        // Phase 1: Charge & Sky Color Change
        line.addTask(new FrameTask<Option, TaskState>(opt -> {
            if (dragon.position().distanceTo(centerPos) > 8.0) {
                Vec3 dir = centerPos.subtract(dragon.position()).normalize();
                dragon.setDeltaMovement(dir.scale(3.5));
                return TaskState.REPEAT;
            }
            dragon.setDeltaMovement(Vec3.ZERO);
            
            if (dragon.level() instanceof ServerLevel world) {
                world.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 20.0F, 0.5F);
                world.players().forEach(p -> p.displayClientMessage(net.minecraft.network.chat.Component.literal("§d§l次元が歪み始めています...！"), true));
                
                // 背景色変更
                PacketDistributor.sendToAllPlayers(new FatalisFlameActivePacket(true, duration + 100, 1));
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0).setRepeat(new Progress(0, 60, 1)));

        // Phase 2: Rotating Convergence (回転しつつ収束)
        FrameTask<Option, TaskState> cycloneTask = new FrameTask<Option, TaskState>(opt -> {
            dragon.setPos(centerPos.x, centerPos.y, centerPos.z);
            dragon.setDeltaMovement(Vec3.ZERO);
            
            // 収束速度は一定（非常にゆっくり進む）
            float linearConvergence = convergence;
            
            // 回転速度は中心に行くにつれて加速させる
            float maxRotateSpeed = isEnraged ? 18.0F : 10.0F;
            float minRotateSpeed = 2.0F;
            float rotateSpeed = minRotateSpeed + (maxRotateSpeed - minRotateSpeed) * linearConvergence;
            
            currentRotation += rotateSpeed;
            dragon.setYRot(currentRotation);
            dragon.setYHeadRot(currentRotation);
            // 収束に合わせて角度を深くし、最後は真下(90度)を向くように調整
            dragon.setXRot(20.0F + (70.0F * linearConvergence));

            if (dragon.level() instanceof ServerLevel world) {
                int beamCount = isEnraged ? 4 : 2;
                Vec3 mouthPos = DragonBreathUtility.getMouthPosition(dragon);

                // スクリーンシェイクの強化
                if (dragon.tickCount % 4 == 0) {
                    float intensity = 0.2F + linearConvergence * 1.0F;
                    PacketDistributor.sendToAllPlayers(new ScreenShakePacket(intensity, 12));
                }

                for (int i = 0; i < beamCount; i++) {
                    float angle = currentRotation + (i * (360.0F / beamCount));
                    float rad = angle * (float) (Math.PI / 180.0);
                    
                    // 収束ロジック
                    double horizontalScale = Math.max(0.0, 1.0 - linearConvergence);
                    double vx = -Math.sin(rad) * horizontalScale;
                    double vz = -Math.cos(rad) * horizontalScale;
                    double vy = -0.2 - (0.8 * linearConvergence); 
                    
                    Vec3 beamDir = new Vec3(vx, vy, vz).normalize();
                    Vec3 beamEnd = mouthPos.add(beamDir.scale(160.0));
                    
                    BeamEntity beam;
                    if (beams.size() <= i) {
                        beam = new BeamEntity(ModEntities.BEAM.get(), world);
                        beam.setLifeTime(duration + 40);
                        beam.setBeamColor(0.8F, 0.0F, 1.0F); 
                        world.addFreshEntity(beam);
                        beams.add(beam);
                    } else {
                        beam = beams.get(i);
                    }
                    
                    float pulse = (float) Math.sin(dragon.tickCount * 0.4F) * 0.1F;
                    beam.setRadius(0.25F + (0.5F * linearConvergence) + pulse);
                    beam.setGlow(0.8F + linearConvergence * 1.2F);
                    
                    HitResult hit = world.clip(new ClipContext(mouthPos, beamEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                    Vec3 impactPos = hit.getType() == HitResult.Type.MISS ? beamEnd : hit.getLocation();
                    
                    beam.setPos(mouthPos.x, mouthPos.y, mouthPos.z);
                    beam.setTargetPos(impactPos);

                    if (dragon.tickCount % 2 == 0) {
                        BlockPos bp = BlockPos.containing(impactPos);
                        if (!impactPoints.contains(bp)) impactPoints.add(bp);
                    }

                    DragonBreathUtility.spawnBreathParticles(world, mouthPos.add(beamDir.scale(5)), beamDir.scale(4.0), 3, true, 1.0F, linearConvergence);
                    DragonBreathUtility.spawnSplashParticles(world, impactPos, 5, true, linearConvergence);
                    
                    float damage = (isEnraged ? 30.0F : 16.0F) * (1.0F + linearConvergence); 
                    AABB damageLine = new AABB(mouthPos, impactPos).inflate(4.0);
                    world.getEntitiesOfClass(LivingEntity.class, damageLine, e -> e != dragon).forEach(victim -> {
                        Vec3 vPos = victim.position();
                        Vec3 lineVec = impactPos.subtract(mouthPos);
                        double t = Math.max(0, Math.min(1, vPos.subtract(mouthPos).dot(lineVec) / lineVec.lengthSqr()));
                        Vec3 projection = mouthPos.add(lineVec.scale(t));
                        if (vPos.distanceToSqr(projection) < 25.0) {
                             victim.hurt(world.damageSources().mobAttack(dragon), damage);
                             victim.setRemainingFireTicks(40);
                        }
                    });
                }

                if (dragon.tickCount % 3 == 0) {
                    world.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 10.0F, 0.5F + linearConvergence * 1.0F);
                }
            }
            
            convergence = Math.min(1.0F, convergence + (1.0F / duration));

            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        
        cycloneTask.setRepeat(new Progress(0, duration, 1));
        line.addTask(cycloneTask);

        // Phase 3: Final Cataclysm & Recovery (一斉起爆と休息)
        line.addTask(new FrameTask<Option, TaskState>(opt -> {
            for (BeamEntity b : beams) if (b.isAlive()) b.discard();
            beams.clear();
            
            if (dragon.level() instanceof ServerLevel world) {
                PacketDistributor.sendToAllPlayers(new FatalisFlameActivePacket(false, 0, 0));

                world.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 20.0F, 0.5F);
                world.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 15.0F, 1.2F);
                world.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 15.0F, 0.5F);
                
                // 記録したすべての地点を爆破
                for (BlockPos p : impactPoints) {
                    // 地形破壊を無効化 (NONE)
                    world.explode(dragon, p.getX()+0.5, p.getY()+0.5, p.getZ()+0.5, 5.0F, false, Level.ExplosionInteraction.NONE);
                    
                    // 付近のエンティティに最大HPの100%ダメージを与え、強く吹き飛ばす
                    AABB explosionArea = new AABB(p).inflate(5.0);
                    Vec3 explosionCenter = new Vec3(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
                    world.getEntitiesOfClass(LivingEntity.class, explosionArea, e -> e != dragon).forEach(victim -> {
                        // 最大HPの150%ダメージ (確殺力を高める)
                        float percentDamage = victim.getMaxHealth() * 1.0F;
                        victim.hurt(world.damageSources().mobAttack(dragon), percentDamage);
                        victim.invulnerableTime = 0; // 連続爆発の重なりを考慮
                        
                        // 強力な吹き飛ばし (外側 + 上向き)
                        Vec3 launchDir = victim.position().subtract(explosionCenter).normalize().scale(2.5).add(0, 1.2, 0);
                        victim.setDeltaMovement(victim.getDeltaMovement().add(launchDir));
                        victim.hurtMarked = true;
                    });
                    
                    // 爆発の演出を強化 (カスタムユーティリティを使用)
                    DragonBreathUtility.spawnFancyExplosion(world, explosionCenter, 2.0, true);
                    DragonBreathUtility.sendForcedParticles(world, ParticleTypes.SONIC_BOOM, p.getX()+0.5, p.getY()+0.5, p.getZ()+0.5, 2, 0.1, 0.1, 0.1, 0);

                    // 100%の確率でブロックを変質
                    DragonBreathUtility.applyEnvironmentEffect(world, p, dragon, true, 1.0);
                }
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 爆発後の余韻（3秒間の硬直演出）
        line.addTask(new FrameTask<Option, TaskState>(opt -> {
            dragon.setDeltaMovement(Vec3.ZERO);
            // 粒子が消えていく演出
            if (dragon.level() instanceof ServerLevel world && dragon.tickCount % 5 == 0) {
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.WHITE_ASH, dragon.getX(), dragon.getY(), dragon.getZ(), 10, 2, 2, 2, 0.05);
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0).setRepeat(new Progress(0, 60, 1)));

        // 最後に飛行再開
        line.addTask(new FrameTask<Option, TaskState>(opt -> {
            this.ticking = false;
            dragon.getPhaseManager().setPhase(EnderDragonPhase.TAKEOFF);
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
