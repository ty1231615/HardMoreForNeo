package org.plugin.hardmore.entities.goals.skills.dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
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
import org.plugin.hardmore.network.packet.FatalisParticlePacket;
import org.plugin.hardmore.utility.Progress;

import java.util.ArrayList;
import java.util.List;

public class DragonCarpetFire<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;
    private Vec3 startPos = null;
    private Vec3 flyDir = null;
    private int activeTicks = 0;
    private final List<BeamEntity> activeBeams = new ArrayList<>();

    public DragonCarpetFire(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    private Vec3 getMouthPosition(EnderDragon dragon) {
        Vec3 look = dragon.getLookAngle();
        Vec3 correctedLook = new Vec3(-look.x, look.y, -look.z);
        return dragon.position().add(0, 1.5, 0).add(correctedLook.scale(6.5));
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
        this.activeTicks = 0;
        this.activeBeams.clear();
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);

        TaskLine<Option, TaskState> line = new TaskLine<>();

        // Phase 1: Fly to Approach Position (島を横切るルートを計算)
        line.addTask(new FrameTask<Option, TaskState>(opt -> {
            // 1. 開始地点を中心から75ブロックの円周上に固定
            double angle = dragon.level().getRandom().nextDouble() * Math.PI * 2;
            this.startPos = new Vec3(Math.cos(angle) * 75, 110, Math.sin(angle) * 75);
            
            // 2. ターゲット座標を島の内側（半径40以内）に制限して、島を横切るベクトルを作る
            Vec3 targetPos = target.position().multiply(1, 0, 1);
            if (targetPos.horizontalDistanceSqr() > 40 * 40) {
                targetPos = targetPos.normalize().scale(40);
            }
            
            this.flyDir = targetPos.subtract(this.startPos.multiply(1, 0, 1)).normalize();
            
            dragon.setPos(startPos.x, startPos.y, startPos.z);
            float yaw = (float) (Mth.atan2(flyDir.z, flyDir.x) * (180 / Math.PI)) + 90;
            dragon.setYRot(yaw);
            dragon.setYHeadRot(yaw);
            
            if (dragon.level() instanceof ServerLevel world) {
                world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 15.0F, 0.6F);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // Phase 2: Carpet Bombing Run (座標指定移動)
        FrameTask<Option, TaskState> bombingTask = new FrameTask<Option, TaskState>(opt -> {
            if (flyDir == null || startPos == null) return TaskState.SUCCESS;

            // 物理演算を上書きする座標指定移動
            double moveSpeed = 1.2; 
            Vec3 nextPos = startPos.add(flyDir.scale(activeTicks * moveSpeed));
            dragon.setPos(nextPos.x, nextPos.y, nextPos.z);
            dragon.setDeltaMovement(Vec3.ZERO); // ドリフト防止

            // セーフティ: 極端な場外（150ブロック）に出た場合は強制終了
            if (nextPos.horizontalDistanceSqr() > 150 * 150) {
                return TaskState.SUCCESS; 
            }

            boolean isEnraged = dragon.getHealth() <= dragon.getMaxHealth() * 0.5F;

            // 向きの固定
            float yaw = (float) (Mth.atan2(flyDir.z, flyDir.x) * (180 / Math.PI)) + 90;
            dragon.setYRot(yaw);
            dragon.setYHeadRot(yaw);
            dragon.setXRot(50.0F); 

            if (dragon.level() instanceof ServerLevel world) {
                Vec3 mouthPos = getMouthPosition(dragon);
                Vec3 look = dragon.getLookAngle();
                Vec3 breathDir = new Vec3(-look.x, look.y, -look.z).normalize();

                // 1. ビームによる軸の表現
                BeamEntity coreBeam;
                if (activeBeams.isEmpty()) {
                    coreBeam = new BeamEntity(ModEntities.BEAM.get(), world);
                    coreBeam.setLifeTime(200);
                    activeBeams.add(coreBeam);
                    world.addFreshEntity(coreBeam);
                } else {
                    coreBeam = activeBeams.get(0);
                }
                
                coreBeam.setPos(mouthPos.x, mouthPos.y, mouthPos.z);
                if (isEnraged) {
                    coreBeam.setBeamColor(0.4F, 0.8F, 1.0F); // ソウル青
                } else {
                    coreBeam.setBeamColor(1.0F, 0.4F, 0.0F); // 炎橙
                }
                coreBeam.setRadius(0.8F + (float)world.random.nextDouble() * 0.4F);
                coreBeam.setGlow(2.0F);

                HitResult hit = world.clip(new ClipContext(mouthPos, mouthPos.add(breathDir.scale(100)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
                Vec3 impactPos = hit.getLocation();
                coreBeam.setTargetPos(impactPos);

                // 2. ビームを覆う高密度の炎パーティクル
                int fireSegments = 12;
                for (int i = 0; i < fireSegments; i++) {
                    double dist = (i + world.random.nextDouble()) * (impactPos.distanceTo(mouthPos) / fireSegments);
                    Vec3 pPos = mouthPos.add(breathDir.scale(dist));
                    
                    // ビームの周囲に散らす
                    float spread = 0.5F + (float)world.random.nextDouble() * 0.8F;
                    Vec3 offset = new Vec3(
                        (world.random.nextDouble() - 0.5) * spread,
                        (world.random.nextDouble() - 0.5) * spread,
                        (world.random.nextDouble() - 0.5) * spread
                    );
                    
                    DragonBreathUtility.spawnFirefallParticles(world, pPos.add(offset), breathDir, 1.5F, isEnraged);
                }

                // 地面へのエリアエフェクト設置
                if (hit.getType() == HitResult.Type.BLOCK) {
                    BlockPos p = BlockPos.containing(impactPos);

                    DragonBreathUtility.spawnSplashParticles(world, impactPos, 15, isEnraged, 1.0F);
                    DragonBreathUtility.applyEnvironmentEffect(world, p, dragon, isEnraged, 0.7);

                    if (dragon.tickCount % 3 == 0) {
                        AreaEffectCloud cloud = new AreaEffectCloud(world, impactPos.x, impactPos.y, impactPos.z);
                        cloud.setOwner(dragon);
                        cloud.setRadius(2.5F); // 初期半径を少し小さく
                        cloud.setDuration(100); // 持続時間を8秒(160)から20秒(400)へ大幅強化
                        cloud.setRadiusPerTick(0.23F); // ゆっくりと拡大していく
                        cloud.setWaitTime(0);
                        cloud.setParticle(isEnraged ? ParticleTypes.SOUL : ParticleTypes.FLAME);
                        
                        // ダメージとデバフの強化
                        cloud.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3)); // 鈍化IV
                        cloud.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 1));
                        if (isEnraged) {
                            cloud.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2)); // 怒り時はウィザーIII追加
                        }
                        
                        world.addFreshEntity(cloud);
                    }
                }

                if (dragon.tickCount % 8 == 0) {
                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 1.4F);
                }
            }

            activeTicks++;
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        bombingTask.setRepeat(new Progress(0, 160, 1)); 
        line.addTask(bombingTask);

        // Phase 3: Finish (中央への強制復帰)
        line.addTask(new FrameTask<Option, TaskState>(opt -> {
            for (BeamEntity beam : activeBeams) {
                if (beam.isAlive()) beam.discard();
            }
            activeBeams.clear();
            
            this.ticking = false;
            
            // 強制的に島の中央へ引き戻す
            dragon.setPos(0, 80, 0);
            dragon.setDeltaMovement(Vec3.ZERO);
            dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
