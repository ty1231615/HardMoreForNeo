package org.plugin.hardmore.entities;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.custom.bob.BobEntity;
import org.plugin.hardmore.entities.custom.BeamTurretEntity;
import org.plugin.hardmore.entities.custom.wither.AstralWItherEntity;
import org.plugin.hardmore.entities.custom.wither.HealingEndCrystal;
import org.plugin.hardmore.entities.projectiles.BeamEntity;
import org.plugin.hardmore.entities.projectiles.HomingBulletEntity;
import org.plugin.hardmore.entities.projectiles.bullet.BulletProjectile;
import org.plugin.hardmore.entities.projectiles.crystal.CrystalProjectile;

import org.plugin.hardmore.entities.projectiles.GrenadeEntity;

import org.plugin.hardmore.entities.projectiles.HardShulkerBullet;
import org.plugin.hardmore.entities.projectiles.MissileEntity;

import java.util.function.Supplier;

public class ModEntities {

    // DeferredRegister の create(Registries.ENTITY_TYPE, modid) スタイルに変更
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Hardmore.MODID);

    public static final Supplier<EntityType<HardShulkerBullet>> HARD_SHULKER_BULLET = ENTITY_TYPES.register("hard_shulker_bullet", () ->
            EntityType.Builder.<HardShulkerBullet>of(HardShulkerBullet::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":hard_shulker_bullet").toString())
    );

    public static final Supplier<EntityType<HealingEndCrystal>> HEALING_ORB = ENTITY_TYPES.register("healing_orb", () ->
            EntityType.Builder.<HealingEndCrystal>of(HealingEndCrystal::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":healing_orb").toString())
    );

    public static final Supplier<EntityType<MissileEntity>> MISSILE = ENTITY_TYPES.register("missile", () ->
            EntityType.Builder.<MissileEntity>of(MissileEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":missile").toString())
    );

    public static final Supplier<EntityType<GrenadeEntity>> GRENADE = ENTITY_TYPES.register("grenade", () ->
            EntityType.Builder.<GrenadeEntity>of(GrenadeEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":grenade").toString())
    );

    public static final Supplier<EntityType<HomingBulletEntity>> HOMING_BULLET = ENTITY_TYPES.register("homing_bullet", () ->
            EntityType.Builder.<HomingBulletEntity>of(HomingBulletEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":homing_bullet").toString())
    );

    public static final Supplier<EntityType<BeamEntity>> BEAM = ENTITY_TYPES.register("beam", () ->
            EntityType.Builder.<BeamEntity>of(BeamEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":beam").toString())
    );

    public static final Supplier<EntityType<BeamTurretEntity>> BEAM_TURRET = ENTITY_TYPES.register("beam_turret", () ->
            EntityType.Builder.<BeamTurretEntity>of(BeamTurretEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(256)
                    .updateInterval(1)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":beam_turret").toString())
    );

    public static final Supplier<EntityType<BobEntity>> Bob = ENTITY_TYPES.register("bob", () ->
            EntityType.Builder.<BobEntity>of(BobEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":bob").toString())
    );

    public static final Supplier<EntityType<AstralWItherEntity>> ASTRAL_WITHER = ENTITY_TYPES.register("astral_wither", () ->
            EntityType.Builder.<AstralWItherEntity>of(AstralWItherEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 3.5F)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":astral_wither").toString())
    );

    public static final Supplier<EntityType<BulletProjectile>> BULLET_PROJECTILE = ENTITY_TYPES.register("bullet_projectile", () ->
            EntityType.Builder.<BulletProjectile>of(BulletProjectile::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(256)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":bullet_projectile").toString())
    );

    public static final Supplier<EntityType<CrystalProjectile>> CRYSTAL_PROJECTILE = ENTITY_TYPES.register("crystal_projectile", () ->
            EntityType.Builder.<CrystalProjectile>of(CrystalProjectile::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .build(ResourceLocation.tryParse(Hardmore.MODID + ":crystal_projectile").toString())
    );

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }

}
