package org.plugin.hardmore.entities.goals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * シュルカーがターゲットを見失っている（遮蔽物に隠れている）際、
 * 稀に視線が通る位置へ強制的にテレポートするAI
 */
public class ShulkerSeekTeleportGoal extends Goal {
    private final Shulker shulker;

    public ShulkerSeekTeleportGoal(Shulker shulker) {
        this.shulker = shulker;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.shulker.isPassenger()) return false;
        LivingEntity target = this.shulker.getTarget();
        // 敵対中であり、かつターゲットが見えていない場合に発動
        if (target != null && target.isAlive() && !this.shulker.getSensing().hasLineOfSight(target)) {
            // かなり稀に発動（約5秒に1回程度の判定成功率）
            return this.shulker.getRandom().nextInt(100) == 0;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        LivingEntity target = this.shulker.getTarget();
        if (target == null || !(this.shulker.level() instanceof ServerLevel level)) return;

        BlockPos targetPos = target.blockPosition();
        BlockPos shulkerPos = this.shulker.blockPosition();

        // 索敵範囲（FOLLOW_RANGE）を基準にテレポート先を探す
        double range = this.shulker.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
        
        for (int i = 0; i < 20; i++) { // 20回試行
            int dx = this.shulker.getRandom().nextInt((int) range) - (int) (range / 2);
            int dy = this.shulker.getRandom().nextInt(16) - 8;
            int dz = this.shulker.getRandom().nextInt((int) range) - (int) (range / 2);
            
            BlockPos destPos = targetPos.offset(dx, dy, dz);
            
            // ブロックの表面（壁、天井、床）を探す
            if (level.getWorldBorder().isWithinBounds(destPos) && level.getBlockState(destPos).isAir()) {
                for (Direction dir : Direction.values()) {
                    BlockPos surfacePos = destPos.relative(dir);
                    if (level.getBlockState(surfacePos).isFaceSturdy(level, surfacePos, dir.getOpposite())) {
                        // シュルカーを配置可能な場所かチェック
                        if (canTeleportTo(level, destPos)) {
                            // 視線チェック
                            Vec3 vecDest = destPos.getBottomCenter().add(0, 0.5, 0);
                            if (level.clip(new net.minecraft.world.level.ClipContext(
                                    vecDest, target.getEyePosition(),
                                    net.minecraft.world.level.ClipContext.Block.VISUAL,
                                    net.minecraft.world.level.ClipContext.Fluid.NONE, this.shulker)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                                
                                // テレポート実行
                                level.playSound(null, shulkerPos, SoundEvents.SHULKER_TELEPORT, net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.0F);
                                this.shulker.moveTo((double)destPos.getX() + 0.5D, (double)destPos.getY(), (double)destPos.getZ() + 0.5D);
                                level.playSound(null, destPos, SoundEvents.SHULKER_TELEPORT, net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.0F);
                                return;
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean canTeleportTo(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isAir() && level.noCollision(this.shulker, this.shulker.getBoundingBox().move(pos.subtract(this.shulker.blockPosition())));
    }
}
