package org.plugin.hardmore.entities.projectiles.bullet;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.utility.utility;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Optional;
import java.util.UUID;

public class BulletProjectile extends Projectile implements GeoEntity {

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Float> START_X = SynchedEntityData.defineId(BulletProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Y = SynchedEntityData.defineId(BulletProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Z = SynchedEntityData.defineId(BulletProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_X = SynchedEntityData.defineId(BulletProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Y = SynchedEntityData.defineId(BulletProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Z = SynchedEntityData.defineId(BulletProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> HAS_HIT = SynchedEntityData.defineId(BulletProjectile.class, EntityDataSerializers.BOOLEAN);

    private double damage = 1.0;
    protected int piercedCount = 0; // 貫通した数
    public static final int MAX_TRACER_LIFE = 10; // 5から10に増やして視認性を向上

    public BulletProjectile(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /**
     * 貫通可能かどうかを返します。サブクラスでオーバーライド可能です。
     */
    protected boolean canPierce() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        // 描画距離を大幅に伸ばす（ビームが見えるように）
        double d0 = 256.0D * getViewScale();
        return distance < d0 * d0;
    }

    public void setDamage(double damage) {
        this.damage = damage;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(START_X, 0.0f);
        builder.define(START_Y, 0.0f);
        builder.define(START_Z, 0.0f);
        builder.define(TARGET_X, 0.0f);
        builder.define(TARGET_Y, 0.0f);
        builder.define(TARGET_Z, 0.0f);
        builder.define(HAS_HIT, false);
    }

    public Vec3 getStartPos() {
        return new Vec3(this.entityData.get(START_X), this.entityData.get(START_Y), this.entityData.get(START_Z));
    }

    public Vec3 getTargetPos() {
        return new Vec3(this.entityData.get(TARGET_X), this.entityData.get(TARGET_Y), this.entityData.get(TARGET_Z));
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && !this.entityData.get(HAS_HIT)) {
            autoHitscan();
        }

        if (this.entityData.get(HAS_HIT)) {
            if (this.tickCount > MAX_TRACER_LIFE) {
                this.discard();
            }
        } else if (this.tickCount > 100) {
            this.discard();
        }

        this.tickCount++;
    }

    private void autoHitscan() {
        Vec3 start = this.position();
        Vec3 vel = this.getDeltaMovement();
        if (vel.lengthSqr() < 0.001) {
            vel = Vec3.directionFromRotation(this.getXRot(), this.getYRot()).scale(6.0);
        }
        
        this.entityData.set(START_X, (float)start.x);
        this.entityData.set(START_Y, (float)start.y);
        this.entityData.set(START_Z, (float)start.z);

        Vec3 rayEnd = start.add(vel.normalize().scale(256.0));
        BlockHitResult blockHit = this.level().clip(new ClipContext(start, rayEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 finalEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : rayEnd;

        // 貫通処理
        AABB searchBox = new AABB(start, finalEnd).inflate(1.0);
        java.util.List<Entity> targets = this.level().getEntities(this, searchBox, this::canHitEntity);
        
        // 距離順にソート
        targets.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(start)));

        for (Entity target : targets) {
            AABB targetBox = target.getBoundingBox().inflate(0.3);
            Optional<Vec3> hitPos = targetBox.clip(start, finalEnd);
            if (hitPos.isPresent()) {
                // 着弾処理
                this.onHitEntity(new EntityHitResult(target, hitPos.get()));
                this.piercedCount++;
                
                // 貫通回数上限に達した、または貫通不可の場合は終了
                if (!this.canPierce()) {
                    finalEnd = hitPos.get();
                    break;
                }
            }
        }

        if (blockHit.getType() != HitResult.Type.MISS && this.piercedCount == 0) {
             this.onHit(blockHit);
        } else if (blockHit.getType() != HitResult.Type.MISS && !this.canPierce()) {
            // すでに貫通限界で止まっている場合は何もしない
        } else if (blockHit.getType() != HitResult.Type.MISS) {
             this.onHit(blockHit);
        }

        this.entityData.set(TARGET_X, (float)finalEnd.x);
        this.entityData.set(TARGET_Y, (float)finalEnd.y);
        this.entityData.set(TARGET_Z, (float)finalEnd.z);
        
        // 移動を停止し、開始地点に留まることでクライアント側での追跡を確実にする
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(HAS_HIT, true);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!this.level().isClientSide) {
            Entity target = result.getEntity();
            target.hurt(this.level().damageSources().thrown(this, this.getOwner()), (float) this.damage);
            target.invulnerableTime = 0; 
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT, result.getLocation().x, result.getLocation().y, result.getLocation().z, 3, 0.05, 0.05, 0.05, 0.1);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity shooter = this.getOwner();
        if (shooter instanceof Fox fox) {
            if (fox.getPersistentData().getBoolean("hardmore:is_tamed")) {
                if (fox.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                    UUID ownerUuid = fox.getPersistentData().getUUID("hardmore:owner_uuid");
                    if (target.getUUID().equals(ownerUuid)) return false;
                }
            }
        }
        return super.canHitEntity(target) && target != shooter;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return this.geoCache; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { this.damage = tag.getDouble("damage"); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { tag.putDouble("damage", this.damage); }
    public void setBaseDamage(double damage) { this.damage = damage; }
}
