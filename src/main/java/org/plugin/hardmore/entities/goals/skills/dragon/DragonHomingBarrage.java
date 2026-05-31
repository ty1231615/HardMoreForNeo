package org.plugin.hardmore.entities.goals.skills.dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;

import java.util.Random;

public class DragonHomingBarrage<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;
    private static final Random RANDOM = new Random();

    public DragonHomingBarrage(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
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
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);

        TaskLine<Option, TaskState> line = new TaskLine<>();

        boolean isEnraged = DragonBreathUtility.isEnraged(dragon);
        int count = isEnraged ? 12 : 6;

        for (int i = 0; i < count; i++) {
            // 各射撃を個別のタスクとして追加し、ディレイで間隔を空ける
            line.addTask(new FrameTask<>(opt -> {
                if (dragon.level() instanceof ServerLevel world && target.isAlive()) {
                    Vec3 mouthPos = DragonBreathUtility.getMouthPosition(dragon);
                    
                    // ターゲット周囲20x20の範囲からランダムな足場を選択
                    double offsetX = (RANDOM.nextDouble() - 0.5) * 20.0;
                    double offsetZ = (RANDOM.nextDouble() - 0.5) * 20.0;
                    BlockPos targetSurfacePos = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, target.blockPosition().offset((int)offsetX, 0, (int)offsetZ));
                    final Vec3 shotTargetPos = Vec3.atCenterOf(targetSurfacePos);

                    // ミサイル発射演出: 最初は上方向にランダムな角度で
                    Vec3 launchDir = new Vec3((RANDOM.nextDouble() - 0.5) * 1.2, 1.2, (RANDOM.nextDouble() - 0.5) * 1.2).normalize();
                    
                    // 初期弾の生成
                    DragonFireball fireball = new DragonFireball(world, dragon, launchDir.scale(0.1));
                    fireball.setPos(mouthPos.x, mouthPos.y, mouthPos.z);
                    fireball.setDeltaMovement(launchDir.scale(1.2));
                    world.addFreshEntity(fireball);

                    // ホーミング用の子タスクライン
                    TaskLine<Option, TaskState> homingLine = new TaskLine<>();
                    homingLine.addTask(new FrameTask<>(o -> {
                        if (fireball.isAlive()) {
                            Vec3 currentPos = fireball.position();
                            Vec3 toTarget = shotTargetPos.subtract(currentPos).normalize();
                            
                            // 古い弾を消し、ターゲットへ向かう新しい弾を生成
                            fireball.discard();
                            DragonFireball homingFireball = new DragonFireball(world, dragon, toTarget.scale(0.2));
                            homingFireball.setPos(currentPos.x, currentPos.y, currentPos.z);
                            homingFireball.setDeltaMovement(toTarget.scale(2.2));
                            world.addFreshEntity(homingFireball);
                            
                            world.playSound(null, currentPos.x, currentPos.y, currentPos.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3.0F, 1.8F);
                        }
                        return TaskState.SUCCESS;
                    }, TaskType.AFTER_STANDING, 20)); // 1秒後にホーミング開始
                    
                    this.handler.addTaskLine(homingLine);

                    world.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 5.0F, 0.8F + RANDOM.nextFloat() * 0.4F);
                    
                    // ドラゴンを少し上に向かせる演出
                    dragon.setXRot(-30.0F);
                    float yaw = (float) (Math.atan2(launchDir.z, launchDir.x) * (180 / Math.PI)) + 90;
                    dragon.setYRot(yaw);
                    dragon.setYHeadRot(yaw);
                }
                return TaskState.SUCCESS;
            }, TaskType.AFTER_STANDING, i == 0 ? 0 : 10));
        }

        // 最後にスキル終了処理
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            dragon.getPhaseManager().setPhase(EnderDragonPhase.TAKEOFF);
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 30));

        this.handler.addTaskLine(line);
    }
}
