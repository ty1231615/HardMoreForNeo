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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.projectiles.BeamEntity;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.Progress;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class DragonAbyssalBeam extends AbstractSkill {
    private final TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler;
    private float lockedYaw = 0;
    private final List<BlockPos> impactedBlocks = new ArrayList<>();
    private int beamTick = 0;
    private final List<BeamEntity> activeBeams = new ArrayList<>();

    public DragonAbyssalBeam(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        if (!(this.self instanceof EnderDragon dragon)) return;
        
        LivingEntity target = dragon.getTarget();
        if (target == null) return;

        boolean isEnraged = DragonBreathUtility.isEnraged(dragon);
        this.ticking = true;
        this.impactedBlocks.clear();
        this.beamTick = 0;
        this.activeBeams.clear();
        TaskLine<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> line = new TaskLine<>();

        // Phase 1: Telegraph (ターゲットをロックし、横軸を固定)
        FrameTask<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> telegraphTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity t = opt.TargetSupplier().get();
            if (Objects.isNull(entity) || Objects.isNull(t)) return TaskState.SUCCESS;

            dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
            dragon.setDeltaMovement(dragon.getDeltaMovement().scale(0.5));

            // ターゲットの方を向く（横軸のみ）
            Vec3 toTarget = t.position().subtract(dragon.position());
            lockedYaw = (float) (Mth.atan2(toTarget.z, toTarget.x) * (180 / Math.PI)) + 90;
            dragon.setYRot(lockedYaw);
            dragon.setYHeadRot(lockedYaw);
            
            // 足元を見る
            dragon.setXRot(60.0F);

            if (dragon.level() instanceof ServerLevel world) {
                DragonBreathUtility.sendForcedParticles(world, ParticleTypes.PORTAL, dragon.getX(), dragon.getY() + 1.5, dragon.getZ(), 30, 1, 1, 1, 0.2);
                if (dragon.tickCount % 5 == 0) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 5.0F, 0.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        telegraphTask.setRepeat(new Progress(0, 40, 1)); // 2秒溜め
        line.addTask(telegraphTask);

        // Phase 2: Sweeping Beam (足元から正面へ)
        FrameTask<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> beamTask = new FrameTask<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState>(opt -> {
            // 横軸を固定
            dragon.setYRot(lockedYaw);
            dragon.setYHeadRot(lockedYaw);
            dragon.setDeltaMovement(Vec3.ZERO);

            // XRotを徐々に上げる (60 -> -20)
            float beamProgress = (float) beamTick / 60.0F; // 3秒かけて薙ぎ払い
            float currentXRot = 60.0F - (80.0F * beamProgress);
            dragon.setXRot(currentXRot);
            beamTick++;

            if (dragon.level() instanceof ServerLevel world) {
                Vec3 startPos = DragonBreathUtility.getMouthPosition(dragon);
                Vec3 lookOrig = dragon.getLookAngle();
                Vec3 baseLook = new Vec3(-lookOrig.x, lookOrig.y, -lookOrig.z);
                
                boolean isFinalPhase = dragon.getTags().contains("hardmore_no_healing") || dragon.getHealth() <= dragon.getMaxHealth() * 0.1F;
                int beamCount = isFinalPhase ? 5 : (isEnraged ? 3 : 1);
                
                // ビームの生成と更新
                for (int i = 0; i < beamCount; i++) {
                    BeamEntity beam;
                    if (activeBeams.size() <= i) {
                        beam = new BeamEntity(ModEntities.BEAM.get(), world);
                        beam.setPos(startPos.x, startPos.y, startPos.z);
                        beam.setLifeTime(70);
                        // 強力な赤色ビームに設定
                        beam.setBeamColor(1.0F, 0.2F, 0.0F);
                        beam.setRadius(0.4F);
                        beam.setGlow(1.5F);
                        world.addFreshEntity(beam);
                        activeBeams.add(beam);
                    } else {
                        beam = activeBeams.get(i);
                        beam.setPos(startPos.x, startPos.y, startPos.z);
                    }

                    // 角度の計算
                    double angleOffset = 0;
                    if (isFinalPhase) {
                        // 10%以下: 5本 (-40, -20, 0, 20, 40)
                        angleOffset = (i - 2) * 20;
                    } else if (isEnraged) {
                        // 50%以下: 3本 (-20, 0, 20)
                        angleOffset = (i - 1) * 20;
                    }
                    
                    // 回転させたLookベクトルを計算
                    float radOffset = (float) Math.toRadians(angleOffset);
                    double cos = Math.cos(radOffset);
                    double sin = Math.sin(radOffset);
                    Vec3 look = new Vec3(
                        baseLook.x * cos - baseLook.z * sin,
                        baseLook.y,
                        baseLook.x * sin + baseLook.z * cos
                    );

                    Vec3 beamEnd = startPos.add(look.scale(128.0));
                    BlockHitResult hit = world.clip(new ClipContext(startPos, beamEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                    Vec3 impactPoint = hit.getType() == HitResult.Type.MISS ? beamEnd : hit.getLocation();

                    beam.setTargetPos(impactPoint);

                    // 演出
                    DragonBreathUtility.sendForcedParticles(world, ParticleTypes.SONIC_BOOM, impactPoint.x, impactPoint.y, impactPoint.z, 1, 0, 0, 0, 0);
                    DragonBreathUtility.sendForcedParticles(world, ParticleTypes.DRAGON_BREATH, impactPoint.x, impactPoint.y, impactPoint.z, 10, 0.5, 0.5, 0.5, 0.1);
                    
                    if (hit.getType() == HitResult.Type.BLOCK) {
                        BlockPos pos = hit.getBlockPos();
                        if (!impactedBlocks.contains(pos)) impactedBlocks.add(pos);
                    }

                    // ダメージ処理
                    double distance = impactPoint.distanceTo(startPos);
                    for (double d = 0; d < distance; d += 2.5) {
                        Vec3 checkPos = startPos.add(look.scale(d));
                        AABB beamArea = new AABB(checkPos.x - 2.5, checkPos.y - 2.5, checkPos.z - 2.5, checkPos.x + 2.5, checkPos.y + 2.5, checkPos.z + 2.5);
                        world.getEntities(dragon, beamArea).forEach(e -> {
                            if (e instanceof LivingEntity le && !(e instanceof EnderDragon)) {
                                le.hurt(world.damageSources().mobAttack(dragon), 35.0F); // 12.0Fから35.0Fへ大幅強化
                            }
                        });
                    }
                }

                if (beamTick % 4 == 0) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 10.0F, 0.7F);
                }
            }

            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        beamTask.setRepeat(new Progress(0, 60, 1));
        line.addTask(beamTask);

        // Phase 3: Detonation (一斉起爆)
        line.addTask(new FrameTask<>(opt -> {
            for (BeamEntity beam : activeBeams) {
                if (beam.isAlive()) beam.discard();
            }
            activeBeams.clear();
            
            if (dragon.level() instanceof ServerLevel world) {
                boolean isEnragedLocal = dragon.getHealth() <= dragon.getMaxHealth() * 0.5F;
                world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 15.0F, 0.5F);
                for (BlockPos pos : impactedBlocks) {
                    // 起爆前にブロックを変質させる
                    DragonBreathUtility.applyEnvironmentEffect(world, pos, dragon, isEnragedLocal, 1.0);
                    
                    world.explode(dragon, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4.0F, false, Level.ExplosionInteraction.NONE);
                    DragonBreathUtility.spawnFancyExplosion(world, new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5), 1.2, isEnragedLocal);
                    DragonBreathUtility.sendForcedParticles(world, ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 100, 0, 0, 0, 1.4);
                }
            }
            this.ticking = false;
            dragon.getPhaseManager().setPhase(EnderDragonPhase.TAKEOFF);
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
