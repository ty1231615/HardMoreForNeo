package org.plugin.hardmore.entities.custom.wither;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class HomingBullet extends ShulkerBullet {

    private LivingEntity target;  // 追尾対象
    private double speed = 0.6;   // 移動速度
    private double turningRate = 0.2; // 旋回速度（0〜1）

    public HomingBullet(EntityType<? extends ShulkerBullet> type, Level level) {
        super(type, level);
    }

    public HomingBullet(EntityType<? extends ShulkerBullet> type, Level level, LivingEntity target, double speed, double turningRate) {
        super(type,level);
        this.target = target;
        this.speed = speed;
        this.turningRate = turningRate;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.target != null && this.target.isAlive()) {
            Vec3 direction = target.getEyePosition().add(0, target.getBbHeight() * 0.5, 0)
                    .subtract(this.position()).normalize();

            // 現在の進行方向を取得
            Vec3 currentMotion = this.getDeltaMovement().normalize();

            // 補間してなめらかに追尾
            Vec3 newMotion = currentMotion.add(
                    direction.subtract(currentMotion).scale(this.turningRate)
            ).normalize().scale(this.speed);

            this.setDeltaMovement(newMotion);
            Vec3 vec = this.getDeltaMovement();
            this.lerpMotion(vec.x,vec.y,vec.z);

        }

    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // 爆発ダメージは無効化、それ以外は通常の処理へ委譲
        if (!source.is(DamageTypes.EXPLOSION)) {
            return super.hurt(source, amount);
        }
        return false;
    }
}
