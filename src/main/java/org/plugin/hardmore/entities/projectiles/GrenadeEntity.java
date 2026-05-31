package org.plugin.hardmore.entities.projectiles;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.ModEntities;

import net.minecraft.network.syncher.SynchedEntityData;

import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.network.syncher.SynchedEntityData;

public class GrenadeEntity extends ShulkerBullet {
    private int fuse = 120;
    private int bounces = 0;
    private static final int MAX_BOUNCES = 3;
    private boolean dead = false;

    public GrenadeEntity(EntityType<? extends ShulkerBullet> type, Level level) {
        super(type, level);
    }

    public GrenadeEntity(Level level, LivingEntity owner) {
        super(ModEntities.GRENADE.get(), level);
        this.setOwner(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
    }

    @Override
    public void tick() {
        if (this.dead) return;
        // ShulkerBulletの特殊な追尾挙動を回避するため、baseTick/projectileのtickを模倣
        if (!this.level().isClientSide) {
            this.setSharedFlag(6, this.isCurrentlyGlowing());
        }
        this.baseTick();

        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            this.level().addParticle(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        } else {
            if (--this.fuse <= 0) {
                this.explode();
                return;
            }
        }
        
        // 移動処理
        Vec3 motion = this.getDeltaMovement();
        
        // 重力の適用
        motion = motion.add(0, -0.05, 0);
        
        // 当たり判定のチェック
        HitResult hitresult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitresult.getType() != HitResult.Type.MISS) {
            this.onHit(hitresult);
            if (this.dead) return;
            // 跳ね返りなどでモーションが変わった可能性があるため再取得
            motion = this.getDeltaMovement();
        }

        double d0 = this.getX() + motion.x;
        double d1 = this.getY() + motion.y;
        double d2 = this.getZ() + motion.z;
        this.updateRotation();

        this.setPos(d0, d1, d2);
        
        // 空気抵抗の適用 (重力を適用した後の速度に対してかける)
        this.setDeltaMovement(motion.scale(0.99F));
    }

    @Override
    protected boolean canHitEntity(net.minecraft.world.entity.Entity target) {
        // モブ（およびプレイヤー）に当たっても爆発しないように、エンティティとの衝突判定を無視する
        return false;
    }

    @Override
    protected void onHit(HitResult result) {
        if (this.dead) return;
        HitResult.Type type = result.getType();
        if (type == HitResult.Type.ENTITY) {
            this.onHitEntity((EntityHitResult)result);
        } else if (type == HitResult.Type.BLOCK) {
            this.onHitBlock((BlockHitResult)result);
        }
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (this.dead) return false;
        if (!this.level().isClientSide) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.METAL_HIT, SoundSource.HOSTILE, 1.0f, 0.5f);
            this.explode();
            return true;
        }
        return false;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (this.dead) return;
        if (!this.level().isClientSide) {
            this.explode();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (this.dead) return;
        if (!this.level().isClientSide) {
            Vec3 motion = this.getDeltaMovement();
            Vec3 normal = Vec3.atLowerCornerOf(result.getDirection().getNormal());
            
            double dot = motion.dot(normal);
            Vec3 reflection = motion.subtract(normal.scale(2.0 * dot));
            
            this.setDeltaMovement(reflection.scale(0.5));
            this.bounces++;
            
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.METAL_HIT, SoundSource.HOSTILE, 1.0f, 2.0f);

            if (this.bounces > MAX_BOUNCES) {
                this.explode();
            }
        }
    }

    private void explode() {
        if (this.dead) return;
        this.dead = true;
        if (!this.level().isClientSide) {
            this.level().explode(this.getOwner(), this.getX(), this.getY(), this.getZ(), 2.0f, Level.ExplosionInteraction.NONE);
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("fuse", this.fuse);
        tag.putInt("bounces", this.bounces);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.fuse = tag.getInt("fuse");
        this.bounces = tag.getInt("bounces");
    }
}
