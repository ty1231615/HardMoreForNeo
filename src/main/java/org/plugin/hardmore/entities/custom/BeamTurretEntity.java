package org.plugin.hardmore.entities.custom;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.effects.ModEffects;

import java.util.List;

public class BeamTurretEntity extends Entity {
    private static final EntityDataAccessor<Integer> LIFE_TIME = SynchedEntityData.defineId(BeamTurretEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BEAM_TYPE = SynchedEntityData.defineId(BeamTurretEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ROTATION_SPEED = SynchedEntityData.defineId(BeamTurretEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DAMAGE = SynchedEntityData.defineId(BeamTurretEntity.class, EntityDataSerializers.FLOAT);

    private Entity owner;

    public BeamTurretEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LIFE_TIME, 100);
        builder.define(BEAM_TYPE, 0);
        builder.define(ROTATION_SPEED, 2.0f);
        builder.define(DAMAGE, 4.0f);
    }

    public void setOwner(Entity owner) {
        this.owner = owner;
    }

    public void setLifeTime(int life) {
        this.entityData.set(LIFE_TIME, life);
    }

    public void setBeamType(int type) {
        this.entityData.set(BEAM_TYPE, type);
    }

    public int getBeamType() {
        return this.entityData.get(BEAM_TYPE);
    }

    public void setRotationSpeed(float speed) {
        this.entityData.set(ROTATION_SPEED, speed);
    }

    public float getRotationSpeed() {
        return this.entityData.get(ROTATION_SPEED);
    }

    public void setDamage(float damage) {
        this.entityData.set(DAMAGE, damage);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double d0 = 256.0D * getViewScale();
        return distance < d0 * d0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            ServerLevel world = (ServerLevel) this.level();
            int life = this.entityData.get(LIFE_TIME);
            if (life <= 0) {
                this.discard();
                return;
            }
            this.entityData.set(LIFE_TIME, life - 1);

            int type = getBeamType();

            // 火花パーティクルの演出 (エネルギー漏れ)
            if (this.random.nextFloat() < 0.3f) {
                world.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.5, this.getZ(), 3, 0.2, 0.2, 0.2, 0.1);
            }
            if (this.random.nextFloat() < 0.1f) {
                world.sendParticles(ParticleTypes.SCRAPE, this.getX(), this.getY() + 0.5, this.getZ(), 1, 0.3, 0.3, 0.3, 0.05);
            }

            // エネルギーが溢れ出し、制御を失っているような禍々しい演出
            if (this.tickCount % 20 == 1) { // 1秒おき
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.0F, 0.5F);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 0.3F, 0.1F); // 非常に低い断末魔
                
                // ビームタイプに応じた特徴的な不気味な音
                switch (type) {
                    case 1 -> // 毒: 泡立つ・溶ける音
                        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 0.8F, 0.5F);
                    case 2 -> // 弱体化: 魂が吸い取られるような音
                        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.2F, 0.5F);
                }
            }
            
            if (this.tickCount % 4 == 0) { // 短い間隔で不規則なエネルギー音
                float randomPitch = 0.5F + this.random.nextFloat() * 1.5F;
                // バチバチという電気火花のような音
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 0.5F, randomPitch);
                // ビーコンの唸りをより大きく、不規則に
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.1F + (this.random.nextFloat() * 0.2F));
                
                if (type == 1 && this.random.nextFloat() < 0.5f) { // 毒タイプ専用の追加音
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 0.6F, 0.2F);
                }
            }
            
            if (this.tickCount % 10 == 0) {
                // 金属が擦れる・軋むような、より馴染む音
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, 0.4F, 0.2F);
                // 高エネルギーの放出音
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ELDER_GUARDIAN_HURT, SoundSource.HOSTILE, 0.8F, 0.5F + this.random.nextFloat());
                
                if (type == 2) { // 弱体化タイプ専用の追加音
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.VEX_AMBIENT, SoundSource.HOSTILE, 0.5F, 0.2F);
                }
            }

            // Logic moved from BeamTurret skill to here
            float rotationSpeed = getRotationSpeed();
            float currentYaw = (this.tickCount * rotationSpeed) % 360;
            double range = 100.0;
            float damage = this.entityData.get(DAMAGE);

            for (int i = 0; i < 4; i++) {
                float angle = currentYaw + (i * 90);
                double rad = Math.toRadians(angle);
                Vec3 dir = new Vec3(Math.cos(rad), 0, Math.sin(rad));

                // プレイヤーの足元付近を通るように調整
                List<LivingEntity> targets = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(range), e -> e != (Object)this && (owner == null || e != owner));
                for (LivingEntity t : targets) {
                    Vec3 toT = t.position().subtract(this.position());
                    double dist = toT.length();
                    if (dist <= range) {
                        // 水平方向のドット積で判定
                        Vec3 horizontalToT = new Vec3(toT.x, 0, toT.z).normalize();
                        double dot = horizontalToT.dot(dir);
                        
                        // 1. ビームの直線上にいるか (水平判定)
                        // 2. 高さが「足元以上、腰以下」か (垂直判定: ジャンプで回避可能に)
                        double verticalDist = t.getY() - this.getY();
                        if (dot > 0.99 && verticalDist >= -0.5 && verticalDist <= 0.8) {
                            applyEffect(t, type, damage);
                        }
                    }
                }
            }
        }
    }

    private void applyEffect(LivingEntity t, int type, float damage) {
        net.minecraft.world.damagesource.DamageSource source = (owner instanceof LivingEntity le) 
            ? this.level().damageSources().mobAttack((Mob) (le instanceof Mob ? le : null)) // mobAttack expects Mob, but we can use indirect if needed
            : this.level().damageSources().magic();
            
        // Correcting the source logic: if owner is a Mob, use mobAttack. 
        // If owner exists but isn't a Mob (unlikely for boss skills), fallback to magic from that entity.
        if (owner instanceof Mob mob) {
            source = this.level().damageSources().mobAttack(mob);
        } else if (owner instanceof LivingEntity le) {
            source = this.level().damageSources().indirectMagic(this, le);
        }

        switch (type) {
            case 0 -> t.hurt(source, damage);
            case 1 -> {
                t.hurt(source, 1.0F);
                t.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
            }
            case 2 -> {
                t.hurt(source, 1.0F);
                t.addEffect(new MobEffectInstance(ModEffects.weakness_status, 200, 1));
            }
        }
        t.hurtMarked = true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        this.entityData.set(LIFE_TIME, compound.getInt("LifeTime"));
        this.entityData.set(BEAM_TYPE, compound.getInt("BeamType"));
        this.entityData.set(ROTATION_SPEED, compound.getFloat("RotationSpeed"));
        this.entityData.set(DAMAGE, compound.getFloat("Damage"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("LifeTime", this.entityData.get(LIFE_TIME));
        compound.putInt("BeamType", this.entityData.get(BEAM_TYPE));
        compound.putFloat("RotationSpeed", this.entityData.get(ROTATION_SPEED));
        compound.putFloat("Damage", this.entityData.get(DAMAGE));
    }
}
