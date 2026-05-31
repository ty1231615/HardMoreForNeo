package org.plugin.hardmore.entities.projectiles;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.plugin.hardmore.effects.ModEffects;
import org.plugin.hardmore.entities.ModEntities;

public class HardShulkerBullet extends ShulkerBullet {
    private static final EntityDataAccessor<Integer> BULLET_TYPE = SynchedEntityData.defineId(HardShulkerBullet.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(HardShulkerBullet.class, EntityDataSerializers.INT);

    public enum Type {
        NORMAL(0),
        LACERATION(1),
        INFESTED(2),
        WEAKNESS(3),
        POISON(4),
        SLAM(5),
        CLONE(6),
        MISSILE(7);

        final int id;
        Type(int id) { this.id = id; }
        public static Type byId(int id) {
            for (Type t : values()) if (t.id == id) return t;
            return NORMAL;
        }
    }

    private int shootTimer = 0;
    private int bounceCount = 0;
    private int lifeTime = 0;
    private boolean isSubBullet = false;
    private float bulletHealth = 10.0F;

    public HardShulkerBullet(EntityType<? extends ShulkerBullet> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) {
            return false;
        } else {
            if (!this.level().isClientSide) {
                this.bulletHealth -= amount;
                if (this.bulletHealth <= 0) {
                    this.discard();
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 3, 0.1, 0.1, 0.1, 0.02);
                        sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SHULKER_BULLET_HIT, SoundSource.HOSTILE, 1.0F, 1.0F);
                    }
                } else {
                    this.markHurt();
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY(), this.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
                        sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_BREAK, SoundSource.HOSTILE, 0.5F, 2.0F);
                    }
                }
            }
            return true;
        }
    }

    public void setSubBullet(boolean subBullet) {
        this.isSubBullet = subBullet;
    }

    public boolean isSubBullet() {
        return this.isSubBullet;
    }

    public void setBulletType(Type type) {
        this.entityData.set(BULLET_TYPE, type.id);
    }

    public Type getBulletType() {
        return Type.byId(this.entityData.get(BULLET_TYPE));
    }

    public void setTarget(Entity target) {
        this.entityData.set(TARGET_ID, target != null ? target.getId() : -1);
    }

    public Entity getTargetEntity() {
        int id = this.entityData.get(TARGET_ID);
        return id != -1 ? this.level().getEntity(id) : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BULLET_TYPE, 0);
        builder.define(TARGET_ID, -1);
    }

    private int poisonStopTimer = 0;
    private double poisonSpeed = 0.1;
    private Vec3 poisonDir = null;
    private double lacerationSpeed = 0.1;
    private Vec3 lacerationDir = null;
    private Vec3 fixedDirection = null;

    private int spawnProtection = 5;

    @Override
    public void tick() {
        if (spawnProtection > 0) spawnProtection--;
        
        if (!this.level().isClientSide) {
            Entity target = getTargetEntity();
            Type type = getBulletType();
            
            if (type == Type.CLONE) {
                // Clone bullets disappear after 15 seconds (300 ticks)
                lifeTime++;
                if (lifeTime >= 300) {
                    this.discard();
                    return;
                }

                // Clone bullets move in a wide spiral with SLIGHT homing
                if (target != null && target.isAlive()) {
                    double angle = (this.tickCount * 0.2);
                    Vec3 side = new Vec3(Math.cos(angle), Math.sin(angle), Math.cos(angle * 0.5)).scale(0.15);
                    Vec3 toTarget = target.getBoundingBox().getCenter().subtract(this.position()).normalize();
                    this.setDeltaMovement(this.getDeltaMovement().add(toTarget.scale(0.04)).add(side).normalize().scale(0.5));
                }
                
                shootTimer++;
                if (shootTimer >= 30) {
                    shootTimer = 0;
                    shootLinearBullet();
                }
            } else if (type == Type.POISON) {
                applyPoisonMovement(target);
            } else if (type == Type.LACERATION) {
                applyLacerationMovement(target);
            } else if (type == Type.NORMAL) {
                // Normal bullets disappear after 15 seconds (300 ticks)
                lifeTime++;
                if (lifeTime >= 300) {
                    this.discard();
                    return;
                }
                
                // Normal bullets fly in a straight line at constant speed
                if (this.getDeltaMovement().lengthSqr() < 0.01) {
                    if (target != null) {
                        this.setDeltaMovement(target.getEyePosition().subtract(this.position()).normalize().scale(0.4));
                    } else {
                        this.setDeltaMovement(new Vec3(0, -0.1, 0));
                    }
                }
                // Maintain constant velocity
                this.setDeltaMovement(this.getDeltaMovement().normalize().scale(0.4));
            } else if (target != null && target.isAlive()) {
                applySpecializedHoming(target);
            }
        }
        
        entityTick();
        
        if (this.level().isClientSide) {
            spawnTrailParticles();
        }
    }

    private void applyPoisonMovement(Entity target) {
        if (target == null || !target.isAlive()) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.95));
            return;
        }

        // Periodically update direction and speed without stopping
        if (poisonDir == null || (this.random.nextFloat() < 0.04F && this.tickCount > 10)) {
            poisonDir = target.getBoundingBox().getCenter().subtract(this.position()).normalize();
            // Constant randomized speed for this segment of flight
            poisonSpeed = 0.2 + this.random.nextDouble() * 0.4;
        }

        // Add jitter/instability
        Vec3 jitter = new Vec3(this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5).scale(0.2);
        Vec3 jitteredDir = poisonDir.add(jitter).normalize();

        // Obstacle avoidance for jitter
        HitResult check = this.level().clip(new net.minecraft.world.level.ClipContext(
            this.position(), this.position().add(jitteredDir.scale(1.2)),
            net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this
        ));
        
        Vec3 finalDir = (check.getType() == HitResult.Type.BLOCK) ? poisonDir : jitteredDir;
        this.setDeltaMovement(finalDir.scale(poisonSpeed));
    }

    private void applyLacerationMovement(Entity target) {
        if (target == null || !target.isAlive()) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.95));
            return;
        }

        // Steering frequency lowered from 0.35 to 0.15 for a more sustained jitter
        if (lacerationDir == null || this.random.nextFloat() < 0.15F) {
            Vec3 toTarget = target.getBoundingBox().getCenter().subtract(this.position()).normalize();
            
            // Add "blur" (random noise) to the steering vector
            Vec3 blur = new Vec3(
                this.random.nextDouble() - 0.5,
                this.random.nextDouble() - 0.5,
                this.random.nextDouble() - 0.5
            ).scale(0.5); // Magnitude of the "blur"
            
            lacerationDir = toTarget.add(blur).normalize();
            lacerationSpeed = 0.3 + this.random.nextDouble() * 0.4;
        }

        // Subtle per-tick "shiver" to enhance the blur effect without wide diffusion
        Vec3 shiver = new Vec3(
            this.random.nextDouble() - 0.5,
            this.random.nextDouble() - 0.5,
            this.random.nextDouble() - 0.5
        ).scale(0.05);
        
        Vec3 finalDir = lacerationDir.add(shiver).normalize();

        // Better predictive obstacle avoidance
        HitResult check = this.level().clip(new net.minecraft.world.level.ClipContext(
            this.position(), this.position().add(finalDir.scale(1.5)),
            net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this
        ));
        
        Vec3 resultDir = (check.getType() == HitResult.Type.BLOCK) ? lacerationDir : finalDir;
        this.setDeltaMovement(resultDir.scale(lacerationSpeed));
    }

    private void applySpecializedHoming(Entity target) {
        Type type = getBulletType();
        Vec3 targetPos = target.getBoundingBox().getCenter();
        Vec3 toTarget = targetPos.subtract(this.position()).normalize();
        Vec3 motion = this.getDeltaMovement();
        double speed = 0.35;

        switch (type) {
            case SLAM -> {
                this.setDeltaMovement(motion.add(toTarget.scale(0.03)).normalize().scale(0.5));
            }
            case INFESTED -> {
                double dist = this.position().distanceTo(targetPos);
                double currentSpeed = 0.3 + (Math.max(0, 20.0 - dist) * 0.03); // ターゲットに近いほど加速
                
                // ターゲットへの方向ベクトル
                Vec3 forward = toTarget.normalize();
                
                // 垂直なベクトルを生成（不規則な旋回用）
                Vec3 up = new Vec3(0, 1, 0);
                if (Math.abs(forward.y) > 0.9) up = new Vec3(1, 0, 0);
                Vec3 side = forward.cross(up).normalize();
                Vec3 vertical = forward.cross(side).normalize();
                
                // らせん状の動き + 昆虫のような不規則な揺れ
                double angle = this.tickCount * 0.5;
                double wobbleSize = Math.min(1.2, dist * 0.2); // 遠いほど大きく揺れ、近づくと収束する
                Vec3 offset = side.scale(Math.sin(angle) * wobbleSize).add(vertical.scale(Math.cos(angle * 0.8) * wobbleSize));
                
                Vec3 finalDir = forward.add(offset).normalize();
                // 旋回性能（追従性）を強化
                this.setDeltaMovement(motion.add(finalDir.scale(0.3)).normalize().scale(currentSpeed));
            }
            case WEAKNESS -> {
                if (this.tickCount % 5 == 0) {
                    Vec3 jitter = new Vec3(this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5).scale(0.2);
                    this.setDeltaMovement(motion.add(toTarget.scale(0.2)).add(jitter).normalize().scale(speed));
                } else {
                    this.setDeltaMovement(motion.add(toTarget.scale(0.05)).normalize().scale(speed));
                }
            }
            case MISSILE -> {
                double currentSpeed = 0.6; // Missile is fast
                Vec3 targetVelocity = target.getDeltaMovement();
                double dist = this.position().distanceTo(targetPos);
                double estimatedTicksToImpact = dist / currentSpeed;
                Vec3 predictedPos = targetPos.add(targetVelocity.scale(Math.min(estimatedTicksToImpact, 15.0)));
                Vec3 toPredicted = predictedPos.subtract(this.position()).normalize();
                this.setDeltaMovement(motion.add(toPredicted.scale(0.3)).normalize().scale(currentSpeed));
            }
            default -> {
                this.setDeltaMovement(motion.add(toTarget.scale(0.1)).normalize().scale(speed));
            }
        }
    }

    private void spawnTrailParticles() {
        Type type = getBulletType();
        Vec3 motion = this.getDeltaMovement();
        double speed = motion.length();
        int particleCount = Math.max(1, (int)(speed * 5));
        
        // 基本の軌跡粒子（子弾ならPORTAL、通常ならEND_ROD）
        net.minecraft.core.particles.ParticleOptions baseParticle = this.isSubBullet ? ParticleTypes.PORTAL : ParticleTypes.END_ROD;
        
        // タイプ別の特殊粒子
        net.minecraft.core.particles.ParticleOptions typeParticle = null;
        switch (type) {
            case LACERATION -> typeParticle = ParticleTypes.CRIT;
            case INFESTED -> typeParticle = ParticleTypes.INFESTED;
            case WEAKNESS -> typeParticle = ParticleTypes.SMOKE;
            case POISON -> typeParticle = ParticleTypes.HAPPY_VILLAGER;
            case SLAM -> typeParticle = ParticleTypes.SQUID_INK;
            case CLONE -> typeParticle = ParticleTypes.PORTAL;
            case MISSILE -> typeParticle = ParticleTypes.LARGE_SMOKE;
        }

        // 前フレームの位置から現フレームの位置までを補間する
        double prevX = this.xo;
        double prevY = this.yo + 0.15D;
        double prevZ = this.zo;
        double currX = this.getX();
        double currY = this.getY() + 0.15D;
        double currZ = this.getZ();

        for (int i = 0; i < particleCount; i++) {
            double lerp = (double) i / particleCount;
            // prev から curr への補間
            double px = prevX + (currX - prevX) * lerp;
            double py = prevY + (currY - prevY) * lerp;
            double pz = prevZ + (currZ - prevZ) * lerp;
            
            // 基本の粒子を配置
            this.level().addParticle(baseParticle, true, px, py, pz, 0, 0, 0);
            
            // 特殊粒子も同じく補間して配置
            if (typeParticle != null && this.random.nextFloat() < 0.4F) {
                this.level().addParticle(typeParticle, true, px, py, pz, 0, 0, 0);
                if (type == Type.MISSILE) {
                    this.level().addParticle(ParticleTypes.FLAME, true, px, py, pz, 0, 0, 0);
                }
            }
        }
    }

    private void shootLinearBullet() {
        if (this.level() instanceof ServerLevel serverLevel) {
            HardShulkerBullet bullet = new HardShulkerBullet(ModEntities.HARD_SHULKER_BULLET.get(), serverLevel);
            bullet.copyPosition(this);
            bullet.setOwner(getOwner());
            bullet.setNoGravity(true);
            bullet.setBulletType(Type.NORMAL);
            bullet.setSubBullet(true); // 子弾としてマーク
            
            Entity target = this.getTargetEntity();
            if (target != null) {
                bullet.setTarget(target);
                // Aim towards target's eye position
                Vec3 toTarget = target.getEyePosition().subtract(bullet.position()).normalize().scale(0.4);
                bullet.setDeltaMovement(toTarget);
            } else {
                bullet.setDeltaMovement(new Vec3(0, -0.1, 0));
            }
            
            serverLevel.addFreshEntity(bullet);
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SHULKER_SHOOT, SoundSource.HOSTILE, 1.0F, 1.0F);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        if (result.getType() == HitResult.Type.BLOCK && result instanceof BlockHitResult blockHit) {
            if (this.bounceCount >= 30) {
                this.discard();
                return;
            }
            this.bounceCount++;

            // Universal ricochet logic for all HardShulkerBullets
            Vec3 motion = this.getDeltaMovement();
            net.minecraft.core.Direction face = blockHit.getDirection();
            
            // Reflect the motion vector based on the surface normal
            double rx = motion.x;
            double ry = motion.y;
            double rz = motion.z;
            
            if (face.getAxis() == net.minecraft.core.Direction.Axis.X) rx = -rx;
            else if (face.getAxis() == net.minecraft.core.Direction.Axis.Y) ry = -ry;
            else if (face.getAxis() == net.minecraft.core.Direction.Axis.Z) rz = -rz;
            
            // Update internal direction for POISON/LACERATION type to reflect the bounce
            Vec3 reflected = new Vec3(rx, ry, rz);
            if (getBulletType() == Type.POISON) this.poisonDir = reflected.normalize();
            if (getBulletType() == Type.LACERATION) this.lacerationDir = reflected.normalize();

            // Keep most of the speed, but reduce slightly to prevent extreme chaos
            double multiplier = 0.95;
            this.setDeltaMovement(reflected.scale(multiplier));
            
            if (this.level() instanceof ServerLevel sl) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SHULKER_BULLET_HIT, SoundSource.HOSTILE, 0.5F, 2.0F);
                sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 5, 0.1, 0.1, 0.1, 0.05);
            }
            return; // Skip super.onHit to prevent destruction
        }
        super.onHit(result);
    }

    private void entityTick() {
        this.baseTick();
        Vec3 vec3 = this.getDeltaMovement();
        double d0 = this.getX() + vec3.x;
        double d1 = this.getY() + vec3.y;
        double d2 = this.getZ() + vec3.z;
        this.setPos(d0, d1, d2);
        ProjectileUtil.rotateTowardsMovement(this, 0.5F);
        if (!this.level().isClientSide) {
            HitResult hitresult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hitresult.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, hitresult)) {
                this.onHit(hitresult);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(result.getEntity() instanceof LivingEntity target)) {
            super.onHitEntity(result);
            return;
        }
        Type type = getBulletType();
        super.onHitEntity(result); // Apply base damage and levitation first

        // Always remove vanilla levitation as we are replacing its behavior
        target.removeEffect(MobEffects.LEVITATION);

        // Apply new "Soft Lift" behavior (Upward boost + Slow Falling)
        // Except for SLAM (which is downward)
        if (type != Type.SLAM) {
            target.setDeltaMovement(target.getDeltaMovement().add(0, 1.0, 0));
        }

        switch (type) {
            case LACERATION -> target.addEffect(new MobEffectInstance(ModEffects.laceration, 200, 1));
            case INFESTED -> target.addEffect(new MobEffectInstance(MobEffects.INFESTED, 600, 0));
            case WEAKNESS -> target.addEffect(new MobEffectInstance(ModEffects.weakness_status, 200, 1));
            case POISON -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
            case MISSILE -> {
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), 1.5F, Level.ExplosionInteraction.NONE);
            }
            case SLAM -> {
                // Strong downward slam
                target.setDeltaMovement(target.getDeltaMovement().x, -3.0, target.getDeltaMovement().z);
                // Extra impact damage (Total approx 10 damage)
                target.hurt(this.level().damageSources().mobProjectile(this, getOwner() instanceof LivingEntity lo ? lo : null), 6.0F);
                
                if (target.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.getX(), target.getY(), target.getZ(), 1, 0, 0, 0, 0);
                    sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
            }
        }
    }
}
