package org.plugin.hardmore.entities.projectiles;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BeamEntity extends Entity {
    private static final EntityDataAccessor<Float> TARGET_X = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Y = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Z = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE_TIME = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> COLOR_R = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> COLOR_G = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> COLOR_B = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GLOW = SynchedEntityData.defineId(BeamEntity.class, EntityDataSerializers.FLOAT);

    public BeamEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        // Increase render distance
        double d0 = 256.0D * getViewScale();
        return distance < d0 * d0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TARGET_X, 0.0f);
        builder.define(TARGET_Y, 0.0f);
        builder.define(TARGET_Z, 0.0f);
        builder.define(LIFE_TIME, 0);
        builder.define(COLOR_R, 1.0f);
        builder.define(COLOR_G, 1.0f);
        builder.define(COLOR_B, 1.0f);
        builder.define(RADIUS, 0.15f);
        builder.define(GLOW, 0.5f);
    }

    public void setTargetPos(Vec3 pos) {
        this.entityData.set(TARGET_X, (float) pos.x);
        this.entityData.set(TARGET_Y, (float) pos.y);
        this.entityData.set(TARGET_Z, (float) pos.z);
        this.updateBoundingBox();
    }

    public Vec3 getTargetPos() {
        return new Vec3(this.entityData.get(TARGET_X), this.entityData.get(TARGET_Y), this.entityData.get(TARGET_Z));
    }

    public void setBeamColor(float r, float g, float b) {
        this.entityData.set(COLOR_R, r);
        this.entityData.set(COLOR_G, g);
        this.entityData.set(COLOR_B, b);
    }

    public float getR() { return this.entityData.get(COLOR_R); }
    public float getG() { return this.entityData.get(COLOR_G); }
    public float getB() { return this.entityData.get(COLOR_B); }

    public void setRadius(float radius) {
        this.entityData.set(RADIUS, radius);
        this.updateBoundingBox();
    }

    public float getRadius() { return this.entityData.get(RADIUS); }

    public void setGlow(float glow) {
        this.entityData.set(GLOW, glow);
    }

    public float getGlow() { return this.entityData.get(GLOW); }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        this.updateBoundingBox();
    }

    protected void updateBoundingBox() {
        Vec3 target = this.getTargetPos();
        // ターゲットが(0,0,0)または現在位置に極めて近い場合は、初期状態とみなして小さな範囲に留める
        if (target != null && target.lengthSqr() > 1.0) {
            this.setBoundingBox(new AABB(this.position(), target).inflate(1.0D));
        } else {
            this.setBoundingBox(new AABB(this.position(), this.position()).inflate(0.5D));
        }
    }

    public void setLifeTime(int life) {
        this.entityData.set(LIFE_TIME, life);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            int life = this.entityData.get(LIFE_TIME);
            if (life <= 0) {
                this.discard();
            } else {
                this.entityData.set(LIFE_TIME, life - 1);
            }
        }
        super.tick();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        this.entityData.set(LIFE_TIME, compound.getInt("LifeTime"));
        this.entityData.set(COLOR_R, compound.getFloat("ColorR"));
        this.entityData.set(COLOR_G, compound.getFloat("ColorG"));
        this.entityData.set(COLOR_B, compound.getFloat("ColorB"));
        this.entityData.set(RADIUS, compound.getFloat("Radius"));
        this.entityData.set(GLOW, compound.getFloat("Glow"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("LifeTime", this.entityData.get(LIFE_TIME));
        compound.putFloat("ColorR", this.entityData.get(COLOR_R));
        compound.putFloat("ColorG", this.entityData.get(COLOR_G));
        compound.putFloat("ColorB", this.entityData.get(COLOR_B));
        compound.putFloat("Radius", this.entityData.get(RADIUS));
        compound.putFloat("Glow", this.entityData.get(GLOW));
    }
}
