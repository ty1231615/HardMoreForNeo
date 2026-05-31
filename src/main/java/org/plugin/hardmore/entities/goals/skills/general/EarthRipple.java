package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
import org.plugin.hardmore.mixins.FallingBlockEntityAccessor;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.HashSet;
import java.util.Set;

public class EarthRipple<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final int baseRadius;

    public EarthRipple(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, int baseRadius, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.baseRadius = baseRadius;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        int maxRadius = Math.min(24, baseRadius + (level / 20)); // 最大範囲を制限 (旧: 基礎範囲を拡大、倍率を抑制)
        float damage = 3.0F + (level * 0.4F); // 基礎ダメージを下げ、倍率を増加
        int interval = Math.max(1, 3 - (level / 50)); // レベルが高いほど波が速い

        // 1. Warning Phase
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawCircleIndicator(world, entity.position(), maxRadius);
                if (entity.tickCount % 5 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 20, 1));
        line.addTask(warningTask);

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 2.0F, 0.8F);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        for (int r = 1; r <= maxRadius; r++) {
            final int radius = r;
            line.addTask(new FrameTask<>(opt -> {
                Mob entity = opt.EntitySupplier().get();
                if (entity != null && entity.level() instanceof ServerLevel world) {
                    Set<BlockPos> processedPos = new HashSet<>();
                    
                    // 円周上の密度を計算 (半径が大きいほど点を増やす)
                    int numPoints = (int) (2 * Math.PI * radius * 1.5);
                    for (int i = 0; i < numPoints; i++) {
                        double angle = (2 * Math.PI / numPoints) * i;
                        double x = entity.getX() + Math.cos(angle) * radius;
                        double z = entity.getZ() + Math.sin(angle) * radius;
                        BlockPos pos = new BlockPos((int)Math.floor(x), (int)entity.getY(), (int)Math.floor(z));
                        
                        // 地面を探す
                        BlockPos groundPos = null;
                        for (int dy = 3; dy >= -4; dy--) {
                            BlockPos check = pos.offset(0, dy, 0);
                            BlockState state = world.getBlockState(check);
                            if (!state.isAir() && state.isSolidRender(world, check) && world.getBlockState(check.above()).isAir()) {
                                groundPos = check;
                                break;
                            }
                        }

                        if (groundPos != null && processedPos.add(groundPos)) {
                            BlockState state = world.getBlockState(groundPos);
                            
                            // 破壊不可能（岩盤など）は FallingBlock にしない
                            if (state.getDestroySpeed(world, groundPos) >= 0) {
                                // 本来のブロックは消さずに、その少し上に FallingBlock を生成して飛ばす
                                double spawnX = groundPos.getX() + 0.5;
                                double spawnY = groundPos.getY() + 1.05; // 地面のすぐ上
                                double spawnZ = groundPos.getZ() + 0.5;
                                
                                FallingBlockEntity fallingBlock = FallingBlockEntity.fall(world, groundPos.above(), state);
                                fallingBlock.setPos(spawnX, spawnY, spawnZ);
                                fallingBlock.setDeltaMovement(0, 1.0, 0);
                                fallingBlock.dropItem = false; // アイテム化させない
                                if (fallingBlock instanceof FallingBlockEntityAccessor accessor) {
                                    accessor.setCancelDrop(true);
                                }
                                
                                world.addFreshEntity(fallingBlock);
                            }
                        }
                    }

                    // 範囲内のエンティティにダメージ
                    world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius + 1), e -> e != entity).forEach(target -> {
                        double dist = target.distanceTo(entity);
                        if (Math.abs(dist - radius) < 1.5) {
                            target.hurt(world.damageSources().mobAttack(entity), damage);
                            // 打ち上げの強さを調整
                            target.addDeltaMovement(new Vec3(0, 0.5 + (this.level * 0.005), 0));
                            target.hurtMarked = true;
                        }
                    });

                    if (radius % 2 == 0) {
                        world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 1.0F, 0.5F);
                    }
                }
                return TaskState.SUCCESS;
            }, TaskType.AFTER_STANDING, interval));
        }

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
