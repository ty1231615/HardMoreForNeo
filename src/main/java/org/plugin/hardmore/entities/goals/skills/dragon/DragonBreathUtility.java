package org.plugin.hardmore.entities.goals.skills.dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

public class DragonBreathUtility {
    private static final Random RANDOM = new Random();

    /**
     * ドラゴンが怒り状態（HP50%以下）かどうかを判定します。
     */
    public static boolean isEnraged(net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
        return dragon.getHealth() <= dragon.getMaxHealth() * 0.5F;
    }

    /**
     * ドラゴンの口の座標を計算して返します。
     */
    public static Vec3 getMouthPosition(net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
        Vec3 look = dragon.getLookAngle();
        Vec3 correctedLook = new Vec3(-look.x, look.y, -look.z);
        return dragon.position().add(0, 1.5, 0).add(correctedLook.scale(6.5));
    }

    /**
     * ブレスによるブロック変質と破壊を処理します。
     */
    public static void applyEnvironmentEffect(ServerLevel world, BlockPos pos, LivingEntity dragon, boolean isSoulPhase, double baseChance) {
        applyEnvironmentEffect(world, pos, dragon, isSoulPhase, baseChance, true, false);
    }

    /**
     * ブレスによるブロック変質と破壊をより詳細に制御して処理します。
     * @param canDestroyNormal 通常ブロック（未変質）を破壊可能か
     * @param canDestroyTransformed すでに変質済みのブロックを破壊可能か
     */
    public static void applyEnvironmentEffect(ServerLevel world, BlockPos pos, LivingEntity dragon, boolean isSoulPhase, double baseChance, boolean canDestroyNormal, boolean canDestroyTransformed) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(world, pos) < 0) return;

        // すでに変質済みブロックであるかチェック
        boolean isTransformed = state.is(Blocks.NETHERRACK) || state.is(Blocks.NETHER_GOLD_ORE) || 
                                state.is(Blocks.SOUL_SOIL) || state.is(Blocks.SOUL_SAND) || state.is(Blocks.SAND);

        if (RANDOM.nextDouble() < baseChance) {
            boolean success = false;
            // 未変質のフルブロックの場合は90%で変質させる
            if (!isTransformed && state.isCollisionShapeFullBlock(world, pos) && RANDOM.nextDouble() < 0.9) {
                BlockState transformState;
                if (isSoulPhase) {
                    transformState = RANDOM.nextDouble() < 0.7 ? Blocks.SOUL_SOIL.defaultBlockState() : Blocks.SOUL_SAND.defaultBlockState();
                } else {
                    transformState = RANDOM.nextDouble() < 0.8 ? Blocks.NETHERRACK.defaultBlockState() : Blocks.NETHER_GOLD_ORE.defaultBlockState();
                }
                boolean set = world.setBlockAndUpdate(pos, transformState);
                success = set;
            } else {
                // 変質処理に漏れた場合、または既変質ブロックの場合の破壊判定
                if ((!isTransformed && canDestroyNormal) || (isTransformed && canDestroyTransformed)) {
                    world.destroyBlock(pos, false, dragon);
                    success = true;
                }
            }

            if (success) {
                // 蒸発・破壊演出
                if (RANDOM.nextDouble() < 0.2) {
                    world.playSound(null, pos, net.minecraft.sounds.SoundEvents.LAVA_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.5F + RANDOM.nextFloat());
                    sendForcedParticles(world, ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.05);
                }
                if (RANDOM.nextDouble() < 0.05) {
                    world.playSound(null, pos, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.2F + RANDOM.nextFloat());
                    sendForcedParticles(world, ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
                }
            }
        }

        // 表面に炎を上げる判定
        if (RANDOM.nextDouble() < 0.15) {
            BlockPos firePos = pos.above();
            if (world.getBlockState(firePos).isAir()) {
                BlockState fireState = isSoulPhase ? Blocks.SOUL_FIRE.defaultBlockState() : Blocks.FIRE.defaultBlockState();
                world.setBlockAndUpdate(firePos, fireState);
            }
        }
    }

    /**
     * 指定されたServerLevelの全プレイヤーに対して、パーティクルを送信します。
     */
    public static void sendForcedParticles(ServerLevel world, net.minecraft.core.particles.ParticleOptions particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        for (net.minecraft.server.level.ServerPlayer player : world.players()) {
            world.sendParticles(player, particle, true, x, y, z, count, dx, dy, dz, speed);
        }
    }

    /**
     * 滝のように流れる高密度の炎パーティクルを生成します。
     * FLAME, SMOKE, LAVAを組み合わせ、速度をランダム化することで流体のような質感を表現します。
     */
    public static void spawnFirefallParticles(ServerLevel world, Vec3 startPos, Vec3 direction, float intensity, boolean isSoul) {
        int count = (int) (5 * intensity); // 20倍から5倍へ大幅に削減
        for (int i = 0; i < count; i++) {
            // 速度のランダム化 (滝のような広がりと落差)
            // 進行方向に対してランダムな拡散(Spread)を加える
            double spreadFactor = 0.15 + RANDOM.nextDouble() * 0.25;
            double speedMult = 0.8 + RANDOM.nextDouble() * 1.8;
            
            Vec3 velocity = direction.scale(speedMult).add(
                (RANDOM.nextDouble() - 0.5) * spreadFactor,
                (RANDOM.nextDouble() - 0.5) * spreadFactor,
                (RANDOM.nextDouble() - 0.5) * spreadFactor
            );

            // 粒子の発生位置もわずかに散らすことで「太さ」を出す
            double posOffset = 0.5 + RANDOM.nextDouble() * 1.0;
            Vec3 pPos = startPos.add(
                (RANDOM.nextDouble() - 0.5) * posOffset,
                (RANDOM.nextDouble() - 0.5) * posOffset,
                (RANDOM.nextDouble() - 0.5) * posOffset
            );

            // メインの炎
            sendForcedParticles(world, isSoul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, 
                pPos.x, pPos.y, pPos.z, 1, 0, 0, 0, velocity.length() * 0.1);
            
            // 煙 (ブレスの勢いを表現)
            if (RANDOM.nextDouble() < 0.4) {
                sendForcedParticles(world, ParticleTypes.LARGE_SMOKE, 
                    pPos.x, pPos.y, pPos.z, 1, 0.2, 0.2, 0.2, 0.05);
            }

            // 火の粉/溶岩滴 (重力で落ちる演出)
            if (RANDOM.nextDouble() < 0.25) {
                sendForcedParticles(world, isSoul ? ParticleTypes.SOUL : ParticleTypes.LAVA, 
                    pPos.x, pPos.y, pPos.z, 1, 0.1, 0.1, 0.1, 0.1);
            }
        }
    }

    /**
     * ドラゴンのブレスパーティクルを一括で生成します。
     */
    public static void spawnBreathParticles(ServerLevel world, Vec3 pos, Vec3 velocity, int layerType, boolean isSoul, float density, float intensity) {
        org.plugin.hardmore.network.packet.FatalisParticlePacket packet = 
            new org.plugin.hardmore.network.packet.FatalisParticlePacket(pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z, layerType, isSoul, density, intensity);
        net.neoforged.neoforge.network.PacketDistributor.sendToAllPlayers(packet);
    }

    /**
     * 着弾地点のスプラッシュ演出を一括で生成します。
     */
    public static void spawnSplashParticles(ServerLevel world, Vec3 pos, int count, boolean isSoul, float intensity) {
        // サーバー側のループ回数を減らし、パケット内の密度を上げることでネットワーク負荷を軽減
        int optimizedCount = Math.max(1, count / 4); 
        for (int i = 0; i < optimizedCount; i++) {
            double spread = 2.5 + RANDOM.nextDouble() * 1.5;
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            double vx = Math.cos(angle) * spread;
            double vz = Math.sin(angle) * spread;
            double vy = 0.2 + RANDOM.nextDouble() * 0.5;
            spawnBreathParticles(world, pos, new Vec3(vx, vy, vz), 1, isSoul, 1.5F, intensity);
        }
    }

    /**
     * 極めてド派手な爆発演出を、複数のパーティクルレイヤーを組み合わせて生成します。
     * 衝撃波、飛散する火花、立ち昇る熱気を多層的に表現します。
     */
    public static void spawnFancyExplosion(ServerLevel world, Vec3 pos, double scale, boolean isSoul) {
        // 1. 中心核の強烈な閃光と多重衝撃波
        sendForcedParticles(world, ParticleTypes.FLASH, pos.x, pos.y, pos.z, (int)(5 * scale), 0.2, 0.2, 0.2, 0.0);
        sendForcedParticles(world, ParticleTypes.SONIC_BOOM, pos.x, pos.y, pos.z, (int)(2 * scale), 0.1, 0.1, 0.1, 0.0);
        
        // 2. 放射状に超高速で飛散するエネルギーの断片
        int shardCount = (int)(40 * scale);
        for (int i = 0; i < shardCount; i++) {
            double theta = RANDOM.nextDouble() * Math.PI * 2;
            double phi = Math.acos(2.0 * RANDOM.nextDouble() - 1.0);
            double speed = (1.5 + RANDOM.nextDouble() * 3.5) * scale;
            
            double vx = Math.cos(theta) * Math.sin(phi) * speed;
            double vy = Math.sin(theta) * Math.sin(phi) * speed;
            double vz = Math.cos(phi) * speed;
            
            net.minecraft.core.particles.ParticleOptions mainType = isSoul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
            sendForcedParticles(world, mainType, pos.x, pos.y, pos.z, 1, vx, vy, vz, 0.1);
            
            // 尾を引く火花
            if (i % 2 == 0) {
                sendForcedParticles(world, isSoul ? ParticleTypes.SOUL : ParticleTypes.GLOW, pos.x, pos.y, pos.z, 1, vx * 0.5, vy * 0.5, vz * 0.5, 0.05);
            }
        }
        
        // 3. 上方へ激しく立ち昇る熱気と煙の柱
        int pillarCount = (int)(20 * scale);
        for (int i = 0; i < pillarCount; i++) {
            double ox = (RANDOM.nextDouble() - 0.5) * 2.0 * scale;
            double oz = (RANDOM.nextDouble() - 0.5) * 2.0 * scale;
            double upwardSpeed = (0.5 + RANDOM.nextDouble() * 1.5) * scale;
            sendForcedParticles(world, ParticleTypes.LARGE_SMOKE, pos.x + ox, pos.y, pos.z + oz, 1, 0, upwardSpeed, 0, 0.1);
            if (RANDOM.nextDouble() < 0.5) {
                sendForcedParticles(world, ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x + ox, pos.y, pos.z + oz, 1, 0, upwardSpeed * 0.7, 0, 0.05);
            }
        }
        
        // 4. 地面を叩く衝撃の粒子（土煙/火の粉）
        sendForcedParticles(world, isSoul ? ParticleTypes.SOUL : ParticleTypes.LAVA, pos.x, pos.y, pos.z, (int)(15 * scale), 2.0 * scale, 0.5, 2.0 * scale, 0.2);
        
        // 5. 広範囲に漂う残り火
        if (isSoul) {
            sendForcedParticles(world, ParticleTypes.DRAGON_BREATH, pos.x, pos.y, pos.z, (int)(30 * scale), 3.0 * scale, 3.0 * scale, 3.0 * scale, 0.1);
            sendForcedParticles(world, ParticleTypes.WITCH, pos.x, pos.y, pos.z, (int)(20 * scale), 2.0 * scale, 2.0 * scale, 2.0 * scale, 0.05);
        } else {
            sendForcedParticles(world, ParticleTypes.FLAME, pos.x, pos.y, pos.z, (int)(30 * scale), 3.0 * scale, 3.0 * scale, 3.0 * scale, 0.1);
            sendForcedParticles(world, ParticleTypes.WHITE_ASH, pos.x, pos.y, pos.z, (int)(40 * scale), 4.0 * scale, 4.0 * scale, 4.0 * scale, 0.02);
        }
        
        // 6. 追加の「爆発的な広がり」を感じさせる閃光の粒
        sendForcedParticles(world, ParticleTypes.GLOW, pos.x, pos.y, pos.z, (int)(50 * scale), 5.0 * scale, 5.0 * scale, 5.0 * scale, 0.5);
    }

    /**
     * 討伐時などに呼び出し、一定範囲内のNetherrackやSoulSoilをEndStoneに戻します。
     * 
     * 安全性とパフォーマンスを考慮し、近隣アップデートを抑制した状態で一括処理を行います。
     */
    public static void restoreIsland(ServerLevel world, BlockPos center, int radius) {
        int rSq = radius * radius;
        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
        
        // パフォーマンス向上のため、フラグを調整して処理 (2: 近隣通知抑制, 16: 反応抑制)
        // 数百万ブロックを走査するため、通常の更新通知を行うとサーバーがハングする恐れがあるため
        int flags = 2 | 16;
        
        for (int x = -radius; x <= radius; x++) {
            int xSq = x * x;
            for (int z = -radius; z <= radius; z++) {
                if (xSq + z * z <= rSq) {
                    // エンド島の一般的な高さ範囲 (Y=30 ~ Y=110) を走査
                    // 中心 Y=65 に対して -35 から +45
                    for (int y = -35; y <= 45; y++) {
                        mutablePos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                        BlockState state = world.getBlockState(mutablePos);
                        
                        // ドラゴンのブレスによって生成される可能性のある変質ブロックのみを修復対象とする
                        // プレイヤーが設置した可能性のある「砂」などは除外して安全性を高める
                        boolean isCorruption = state.is(Blocks.NETHERRACK) || state.is(Blocks.NETHER_GOLD_ORE) || 
                                              state.is(Blocks.SOUL_SOIL) || state.is(Blocks.SOUL_SAND);
                        
                        if (isCorruption) {
                            world.setBlock(mutablePos, Blocks.END_STONE.defaultBlockState(), flags);
                        } else if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
                            // 残存している火を消去
                            world.setBlock(mutablePos, Blocks.AIR.defaultBlockState(), flags);
                        }
                    }
                }
            }
        }
    }
}
