package org.plugin.hardmore.entities.projectiles;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

public class HomingBulletEntity extends ShulkerBullet {
    private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(HomingBulletEntity.class, EntityDataSerializers.INT);
    
    private double currentSpeed = 0.3;
    private double currentTurningRate = 0.02;
    private double speedAcceleration = 0.012;
    private double turningRateAcceleration = 0.008;
    private final double maxTurningRate = 0.4;
    private final double maxSpeed = 1.5;
    private int lifeTime = 200;
    private int homingDelay = 0;

    public HomingBulletEntity(EntityType<? extends ShulkerBullet> type, Level level) {
        super(type, level);
    }

    public void setTarget(Entity target) {
        this.entityData.set(TARGET_ID, target != null ? target.getId() : -1);
    }

    public Entity getTargetEntity() {
        int id = this.entityData.get(TARGET_ID);
        return id != -1 ? this.level().getEntity(id) : null;
    }

    public void setInitialSpeed(double speed) {
        this.currentSpeed = speed;
    }

    public void setAcceleration(double acceleration) {
        this.speedAcceleration = acceleration;
    }

    public void setHomingDelay(int delay) {
        this.homingDelay = delay;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TARGET_ID, -1);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            this.setSharedFlag(6, this.isCurrentlyGlowing());
        }
        this.baseTick();

        if (!this.level().isClientSide) {
            if (this.lifeTime-- <= 0) {
                this.discard();
                return;
            }
            // Accelerate speed and turning rate
            this.currentSpeed = Math.min(this.maxSpeed, this.currentSpeed + this.speedAcceleration);
            this.currentTurningRate = Math.min(this.maxTurningRate, this.currentTurningRate + this.turningRateAcceleration);
        }

        Entity target = this.getTargetEntity();
        if (this.homingDelay > 0) {
            this.homingDelay--;
            // Simple movement during delay
        } else if (target != null && target.isAlive()) {
            Vec3 targetPos = target.getBoundingBox().getCenter();
            Vec3 dir = targetPos.subtract(this.position()).normalize();
            Vec3 motion = this.getDeltaMovement();
            
            if (motion.lengthSqr() < 0.01) {
                motion = dir.scale(currentSpeed);
            } else {
                motion = motion.normalize().add(dir.scale(currentTurningRate)).normalize().scale(currentSpeed);
            }
            
            this.setDeltaMovement(motion);
        }

        if (!this.level().isClientSide) {
            HitResult hitresult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hitresult.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, hitresult)) {
                this.onHit(hitresult);
            }
        } else {
            this.level().addParticle(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        }

        this.checkInsideBlocks();
        Vec3 vec3 = this.getDeltaMovement();
        this.setPos(this.getX() + vec3.x, this.getY() + vec3.y, this.getZ() + vec3.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.5F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lifeTime = tag.getInt("LifeTime");
        this.currentSpeed = tag.getDouble("BulletSpeed");
        this.currentTurningRate = tag.getDouble("TurningRate");
        this.speedAcceleration = tag.getDouble("SpeedAcceleration");
        this.homingDelay = tag.getInt("HomingDelay");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTime", this.lifeTime);
        tag.putDouble("BulletSpeed", this.currentSpeed);
        tag.putDouble("TurningRate", this.currentTurningRate);
        tag.putDouble("SpeedAcceleration", this.speedAcceleration);
        tag.putInt("HomingDelay", this.homingDelay);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384.0D;
    }
}
