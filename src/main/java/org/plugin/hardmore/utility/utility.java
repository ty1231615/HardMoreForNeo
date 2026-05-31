package org.plugin.hardmore.utility;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.WeightedElement;

public class utility {


    public static Random random = new Random();

    public static <T> T getRandomByProbability(List<WeightedElement<T>> elements, Random random) {
        double total = 0;
        for (WeightedElement<T> e : elements) {
            total += e.probability;
        }
        double r = random.nextDouble() * total;
        double cumulative = 0;
        for (WeightedElement<T> e : elements) {
            cumulative += e.probability;
            if (r < cumulative) {
                return e.element;
            }
        }
        return null;
    }

    public static int minimum(int value, int min) {
        return Math.max(value, min);
    }

    public static int maximum(int value, int max) {
        return Math.min(value, max);
    }

    public static List<BlockPos> getGround(ServerLevel world, BlockPos basePos, int height, int x, int xx, int y, int yy, int z, int zz) {
        List<BlockPos> grounds = new ArrayList<>();
        
        // 探索範囲が狭い（125ブロック以下）場合は従来の総当たり
        int totalVolume = (x + xx + 1) * (y + yy + 1) * (z + zz + 1);
        if (totalVolume < 125) {
            for (int dx = basePos.getX() - x; dx <= basePos.getX() + xx; dx++) {
                for (int dy = basePos.getY() - y; dy <= basePos.getY() + yy; dy++) {
                    for (int dz = basePos.getZ() - z; dz <= basePos.getZ() + zz; dz++) {
                        BlockPos pos = new BlockPos(dx, dy, dz);
                        if (checkGround(world, pos, height)) {
                            grounds.add(pos.above(1));
                        }
                    }
                }
            }
        } else {
            // 範囲が広い場合はランダムサンプリング（最大100回試行）で計算量を固定
            for (int i = 0; i < 100; i++) {
                int dx = basePos.getX() - x + random.nextInt(x + xx + 1);
                int dy = basePos.getY() - y + random.nextInt(y + yy + 1);
                int dz = basePos.getZ() - z + random.nextInt(z + zz + 1);
                BlockPos pos = new BlockPos(dx, dy, dz);
                if (checkGround(world, pos, height)) {
                    grounds.add(pos.above(1));
                    // 10箇所見つかれば十分と判断して終了
                    if (grounds.size() >= 10) break;
                }
            }
        }

        return grounds;
    }

    private static boolean checkGround(ServerLevel world, BlockPos pos, int height) {
        if (world.getBlockState(pos).isCollisionShapeFullBlock(world, pos)) {
            for (int h = 1; h <= height; h++) {
                if (!world.getBlockState(pos.above(h)).getCollisionShape(world, pos.above(h)).isEmpty()) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    public static List<BlockPos> getGround(ServerLevel world, BlockPos basePos, int height, int rangeX, int rangeY, int rangeZ) {
        return getGround(world, basePos, height, rangeX, rangeX, rangeY, rangeY, rangeZ, rangeZ);
    }

    public static Vec3 DirectionTarget(Vec3 self, Vec3 target) {
        return new Vec3(
                target.x - self.x,
                target.y - self.y,
                target.z - self.z
        ).normalize();
    }

    public static void spawnCircleParticles(Level world, SimpleParticleType particle, Vec3 position, float yaw, float pitch, double radius, int count) {

        for (int i = 0; i < count; i++) {
            // 角度（円周上の点を決める）
            double angle = (2 * Math.PI / count) * i;

            // XZ平面の円を作る
            double x = radius * Math.cos(angle);
            double y = 0;
            double z = radius * Math.sin(angle);

            // --- 回転変換（yaw と pitch を反映） ---
            // Yaw回転（Y軸回り）
            double cosYaw = Math.cos(Math.toRadians(-yaw));
            double sinYaw = Math.sin(Math.toRadians(-yaw));
            double xz = x * cosYaw - z * sinYaw;
            double zz = x * sinYaw + z * cosYaw;

            // Pitch回転（X軸回り）
            double cosPitch = Math.cos(Math.toRadians(-pitch));
            double sinPitch = Math.sin(Math.toRadians(-pitch));
            double yy = y * cosPitch - zz * sinPitch;
            double zz2 = y * sinPitch + zz * cosPitch;

            // 最終座標
            Vec3 pos = position.add(xz, yy, zz2);

            world.addParticle(particle,
                    pos.x, pos.y, pos.z,
                    0, 0, 0);
        }
    }

    public static void spawnSightParticle(ServerLevel level, LivingEntity entity, LivingEntity target, int maxCount) {
        for (int i = 0; i < maxCount; i++) {
            Vec3 look = entity.getLookAngle();
            Vec3 perpendicular = look.cross(new Vec3(0, 1, 0)).normalize().scale(0.5D);

            // ランダムに左右どちらかにオフセット
            if (random.nextBoolean()) {
                perpendicular = perpendicular.scale(-1);
            }

            // ランダムな距離でオフセット
            double distanceOffset = 0.2D + random.nextDouble() * 0.3D;
            Vec3 spawnPos = entity.position().add(0, entity.getEyeHeight() - 0.1F, 0)
                    .add(perpendicular.scale(distanceOffset))
                    .add(look.scale(0.5D));

            // ターゲット方向へのベクトル
            Vec3 toTarget = target.position().add(0, target.getEyeHeight() - 0.1F, 0).subtract(spawnPos).normalize();

            // パーティクルの速度を調整
            double speed = 0.1D + random.nextDouble() * 0.1D;
            Vec3 velocity = toTarget.scale(speed);

            level.addParticle(ParticleTypes.ENCHANTED_HIT,
                    spawnPos.x, spawnPos.y, spawnPos.z,
                    velocity.x, velocity.y, velocity.z);
        }
    }

    public static void spawnPredictedTrajectory(ServerLevel serverLevel, Vec3 startPos, Vec3 initialVelocity,
                                                SimpleParticleType particle, double spacing,
                                                double gravity, int maxTicks, Entity hitBox) {
        Vec3 pos = startPos;
        Vec3 vel = initialVelocity;

        for (int tick = 0; tick < maxTicks; tick++) {
            Vec3 nextPos = pos.add(vel);

            // === 追加: ブロック衝突チェック ===
            ClipContext context = new ClipContext(
                    pos, nextPos,
                    ClipContext.Block.COLLIDER,  // ブロック衝突を確認
                    ClipContext.Fluid.NONE,      // 流体は無視
                    hitBox                         // 発射者など指定なし
            );
            BlockHitResult hitResult = serverLevel.clip(context);

            boolean hitBlock = hitResult.getType() == HitResult.Type.BLOCK;
            if (hitBlock) {
                nextPos = hitResult.getLocation(); // 当たった位置までに変更
            }

            Vec3 diff = nextPos.subtract(pos);
            double distance = diff.length();
            int steps = Math.max(1, (int)(distance / spacing));
            Vec3 step = diff.scale(1.0 / steps);

            for (int i = 0; i <= steps; i++) {
                Vec3 particlePos = pos.add(step.scale(i));
                serverLevel.sendParticles(
                        particle,
                        particlePos.x, particlePos.y, particlePos.z,
                        0,
                        0, 0, 0,
                        0.0
                );
            }

            // === ブロックに当たったら中断 ===
            if (hitBlock) {
                break;
            }

            // 次tickのために更新
            pos = nextPos;
            vel = vel.add(0, -gravity, 0);
        }
    }

    /**
     * 指定された座標間に弾道を模したパーティクルを一瞬で表示させます。
     */
    public static void spawnBulletTrail(Level level, Vec3 start, Vec3 end, SimpleParticleType particle, double spacing) {
        double distance = start.distanceTo(end);
        Vec3 direction = end.subtract(start).normalize();
        int steps = (int) (distance / spacing);

        for (int i = 0; i <= steps; i++) {
            Vec3 pos = start.add(direction.scale(i * spacing));
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(particle, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            } else {
                level.addParticle(particle, pos.x, pos.y, pos.z, 0, 0, 0);
            }
        }
    }

    /**
     * 指定された座標間にBeamEntityによる弾道を一瞬表示させます。
     */
    public static void spawnBulletBeam(Level level, Vec3 start, Vec3 end, int lifeTime) {
        if (!level.isClientSide) {
            org.plugin.hardmore.entities.projectiles.BeamEntity beam = new org.plugin.hardmore.entities.projectiles.BeamEntity(org.plugin.hardmore.entities.ModEntities.BEAM.get(), level);
            beam.setPos(start.x, start.y, start.z);
            beam.setTargetPos(end);
            beam.setLifeTime(lifeTime);
            level.addFreshEntity(beam);
        }
    }


}
