package org.plugin.hardmore.entities.projectiles;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

public class MissileEntity extends ShulkerBullet {
    private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(MissileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_HOMING = SynchedEntityData.defineId(MissileEntity.class, EntityDataSerializers.BOOLEAN);

    private double currentSpeed = 0.2;
    private double currentTurningRate = 0.05;
    private double speedAcceleration = 0.03;
    private double turningRateAcceleration = 0.02;
    private final double maxTurningRate = 0.8; 
    private final double maxSpeed = 1.2;
    private int lifeTime = 200;
    private int homingDelay = 10;
    private float explosionPower = 1.0F;

    public MissileEntity(EntityType<? extends ShulkerBullet> type, Level level) {
        super(type, level);
    }

    public void setTarget(Entity target) {
        this.entityData.set(TARGET_ID, target != null ? target.getId() : -1);
    }

    public Entity getTargetEntity() {
        int id = this.entityData.get(TARGET_ID);
        return id != -1 ? this.level().getEntity(id) : null;
    }

    public void setExplosionPower(float power) {
        this.explosionPower = power;
    }

    public void setHomingDelay(int delay) {
        this.homingDelay = delay;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TARGET_ID, -1);
        builder.define(IS_HOMING, false);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            this.setSharedFlag(6, this.isCurrentlyGlowing());
        }
        this.baseTick();

        if (!this.level().isClientSide) {
            if (this.lifeTime-- <= 0) {
                this.explode();
                return;
            }
            
            // Ceiling detection: if something is directly above, start homing immediately
            boolean nearCeiling = this.level().getBlockState(this.blockPosition().above()).isSolid();
            
            if (this.homingDelay > 0 && !nearCeiling) {
                this.homingDelay--;
                this.entityData.set(IS_HOMING, false);
            } else {
                this.entityData.set(IS_HOMING, true);
            }
        }

        Entity target = this.getTargetEntity();
        boolean isHoming = this.entityData.get(IS_HOMING);

        if (!isHoming) {
            // Fly freely with gravity or current momentum during delay
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.scale(0.98).subtract(0, 0.01, 0)); // Reduced gravity
        } else if (target != null && target.isAlive()) {
            // Run acceleration and homing on both sides for smooth motion
            this.currentSpeed = Math.min(this.maxSpeed, this.currentSpeed + this.speedAcceleration);
            this.currentTurningRate = Math.min(this.maxTurningRate, this.currentTurningRate + this.turningRateAcceleration);

            Vec3 targetPos = target.getBoundingBox().getCenter();
            Vec3 dir = targetPos.subtract(this.position()).normalize();
            Vec3 motion = this.getDeltaMovement();
            
            if (motion.lengthSqr() < 0.01) {
                motion = dir.scale(currentSpeed);
            } else {
                motion = motion.normalize().add(dir.scale(currentTurningRate)).normalize().scale(currentSpeed);
            }
            
            this.setDeltaMovement(motion);
        } else {
            // Target lost, explode or just fly straight
            this.currentSpeed = Math.min(this.maxSpeed, this.currentSpeed + this.speedAcceleration);
            this.setDeltaMovement(this.getDeltaMovement().normalize().scale(currentSpeed));
        }

        if (!this.level().isClientSide) {
            HitResult hitresult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hitresult.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, hitresult)) {
                this.onHit(hitresult);
            }
        } else {
            Vec3 motion = this.getDeltaMovement();
            double speed = motion.length();
            int particleCount = Math.max(1, (int)(speed * 6)); 
            for (int i = 0; i < particleCount; i++) {
                double lerpFactor = (double) i / particleCount;
                double px = this.getX() - motion.x * lerpFactor;
                double py = this.getY() - motion.y * lerpFactor + 0.15D;
                double pz = this.getZ() - motion.z * lerpFactor;
                this.level().addParticle(ParticleTypes.END_ROD , true, px, py, pz, 0.0D, 0.0D, 0.0D);
            }
        }

        this.checkInsideBlocks();
        Vec3 vec3 = this.getDeltaMovement();
        
        // Apply motion
        this.setPos(this.getX() + vec3.x, this.getY() + vec3.y, this.getZ() + vec3.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.5F); // Smooth rotation
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        // Overriding ShulkerBullet.onHitEntity to avoid levitation
        if (!this.level().isClientSide) {
            Entity entity = result.getEntity();
            Entity owner = this.getOwner();
            DamageSource damagesource = this.level().damageSources().mobProjectile(this, owner instanceof LivingEntity ? (LivingEntity)owner : null);
            if (entity.hurt(damagesource, 4.0F) && owner instanceof LivingEntity) {
                // Handle enchantments manually if needed or skip
            }
            this.explode();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        // Skip ShulkerBullet.onHit and call our explode directly for non-entity hits
        if (result.getType() != HitResult.Type.MISS) {
            if (result.getType() == HitResult.Type.ENTITY) {
                this.onHitEntity((EntityHitResult)result);
            } else {
                this.explode();
            }
        }
    }

    private void explode() {
        if (!this.level().isClientSide) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), this.explosionPower, Level.ExplosionInteraction.NONE);
            this.discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lifeTime = tag.getInt("LifeTime");
        this.homingDelay = tag.getInt("HomingDelay");
        this.explosionPower = tag.getFloat("ExplosionPower");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTime", this.lifeTime);
        tag.putInt("HomingDelay", this.homingDelay);
        tag.putFloat("ExplosionPower", this.explosionPower);
    }
}
