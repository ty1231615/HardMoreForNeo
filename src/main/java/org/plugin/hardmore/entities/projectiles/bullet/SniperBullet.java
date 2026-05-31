package org.plugin.hardmore.entities.projectiles.bullet;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class SniperBullet extends BulletProjectile {

    public SniperBullet(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        // ブロック着弾時は標準の挙動（音やパーティクルなし）
        super.onHitBlock(result);
    }

    @Override
    protected boolean canPierce() {
        return this.piercedCount < 3;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        // ヒットしたエンティティを取得
        net.minecraft.world.entity.Entity target = result.getEntity();
        
        if (!this.level().isClientSide) {
            // 吹っ飛ばす方向（弾丸の進行方向を正規化）
            net.minecraft.world.phys.Vec3 motion = this.getDeltaMovement().normalize();
            double strength = 2.5; // 吹っ飛ぶ強さ
            
            // ターゲットに強力な衝撃を与える（少し上向きに飛ばす）
            target.push(motion.x * strength, 0.4, motion.z * strength);
            
            // ターゲットがLivingEntityの場合は、パケットを介してクライアント側にも速度変更を通知
            if (target instanceof net.minecraft.world.entity.LivingEntity) {
                target.hasImpulse = true;
            }

            // 生体着弾時の強烈なサウンド
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), 
                SoundEvents.MACE_SMASH_GROUND_HEAVY,
                net.minecraft.sounds.SoundSource.NEUTRAL, 10.0F, 0.5F);
        }

        // ダメージ適用（discardはBulletProjectile側で制御されるようになったので、ここではダメージのみ）
        if (!this.level().isClientSide) {
            target.hurt(this.level().damageSources().thrown(this, this.getOwner()), (float) 12.0); // スナイパーのダメージ
            target.invulnerableTime = 0;
        }
    }
}
