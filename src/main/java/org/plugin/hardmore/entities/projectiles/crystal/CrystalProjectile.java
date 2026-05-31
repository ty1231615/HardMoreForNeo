package org.plugin.hardmore.entities.projectiles.crystal;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.ModEntities;

import java.util.UUID;

public class CrystalProjectile extends ThrowableItemProjectile {
    public static final ResourceKey<DamageType> CRYSTAL_EXPLOSION = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "crystal_explosion"));

    public CrystalProjectile(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public CrystalProjectile(Level level, LivingEntity owner) {
        super(ModEntities.CRYSTAL_PROJECTILE.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.END_CRYSTAL;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            // 軌跡のパーティクルを追加
            for (int i = 0; i < 3; i++) {
                this.level().addParticle(ParticleTypes.END_ROD, this.getX() + (random.nextDouble() - 0.5) * 0.5, this.getY() + (random.nextDouble() - 0.5) * 0.5, this.getZ() + (random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
                this.level().addParticle(ParticleTypes.PORTAL, this.getX(), this.getY(), this.getZ(), (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2);
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            // パワーアップした爆発 (半径 5.0F に強化)
            float explosionRadius = 5.0F;
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), explosionRadius, false, Level.ExplosionInteraction.NONE);
            
            // 防御無視ダメージの適用
            DamageSource crystalDamage = new DamageSource(this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CRYSTAL_EXPLOSION), this, this.getOwner());
            
            AABB area = this.getBoundingBox().inflate(explosionRadius);
            for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, area)) {
                if (target == this.getOwner()) continue;
                
                double dist = target.distanceTo(this);
                if (dist <= explosionRadius) {
                    // 距離に応じたダメージ減衰 (中心で最大 15.0)
                    float damage = (float) (15.0 * (1.0 - (dist / explosionRadius)));
                    if (damage > 0) {
                        target.hurt(crystalDamage, damage);
                        target.invulnerableTime = 0; // 連続ヒットを許容
                    }
                }
            }

            // 派手な演出
            ((ServerLevel)this.level()).sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 1, 0, 0, 0, 0);
            ((ServerLevel)this.level()).sendParticles(ParticleTypes.DRAGON_BREATH, this.getX(), this.getY(), this.getZ(), 50, 0.5, 0.5, 0.5, 0.1);
            
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        // ダメージとデバフは onHit 内の範囲爆発で処理するため、ここでは追加のデバフのみ行う
        if (result.getEntity() instanceof LivingEntity target) {
            AttributeInstance maxHealth = target.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                // 最大HP減少を強化 (-4.0 HP = ハート2個分)
                maxHealth.addOrUpdateTransientModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath("hardmore", "crystal_corruption"), -4.0, AttributeModifier.Operation.ADD_VALUE));
            }
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 2));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
        }
    }
}
