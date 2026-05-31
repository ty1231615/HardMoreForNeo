package org.plugin.hardmore.utility;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.Config;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.ModAttributes;
import org.plugin.hardmore.effects.ModEffects;
import org.plugin.hardmore.network.EntityStatusSyncPacket;

import java.util.Objects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

@EventBusSubscriber(modid = Hardmore.MODID)
public class DefeatSystemManager {

    public static final String NBT_TOUGHNESS_ACCUMULATION = "hardmore_toughness_accumulation";
    public static final String NBT_LACERATION_ACCUMULATION = "hardmore_laceration_accumulation";
    public static final String NBT_WEAKNESS_ACCUMULATION = "hardmore_weakness_accumulation";

    public static final ResourceLocation RIGID_BODY_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "rigid_body_bonus");

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        updateRigidBodyModifier(entity);
        updateMaxToughness(entity); // 装備変更で最大HPが変わる可能性があるため
    }

    @SubscribeEvent
    public static void onEffectAdd(MobEffectEvent.Added event) {
        if (!event.getEntity().level().isClientSide) {
            updateMaxToughness(event.getEntity()); // エフェクトで最大HPが変わる可能性があるため
        }
    }

    @SubscribeEvent
    public static void onEffectRemove(MobEffectEvent.Remove event) {
        if (!event.getEntity().level().isClientSide) {
            updateMaxToughness(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onEffectExpiry(MobEffectEvent.Expired event) {
        if (!event.getEntity().level().isClientSide) {
            updateMaxToughness(event.getEntity());
        }
    }

    private static void updateRigidBodyModifier(LivingEntity entity) {
        AttributeInstance inst = entity.getAttribute(ModAttributes.MAX_TOUGHNESS);
        if (inst == null) return;

        inst.removeModifier(RIGID_BODY_MODIFIER_ID);

        var rigidBodyEnchantment = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "rigid_body")));
        if (rigidBodyEnchantment.isPresent()) {
            int totalLevel = 0;
            for (ItemStack armor : entity.getArmorSlots()) {
                totalLevel += armor.getEnchantmentLevel(rigidBodyEnchantment.get());
            }

            if (totalLevel > 0) {
                inst.addTransientModifier(new AttributeModifier(RIGID_BODY_MODIFIER_ID, totalLevel * 5.0, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        
        // パケットの同期 (持続時間は StatusEffectManager 側で管理されるため、ここでは簡易的に 0 を渡すか、あるいは StatusEffectManager.syncToAllTracking を呼ぶ)
        if (!entity.level().isClientSide) {
            org.plugin.hardmore.utility.StatusEffectManager.syncToAllTracking(entity);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity entity && !event.getLevel().isClientSide) {
            // 最大靭性を最大HPに基づいて設定
            updateMaxToughness(entity);
            entity.getPersistentData().putDouble("hardmore_last_max_health", entity.getMaxHealth());

            // 剛体エンチャントの状態を反映
            updateRigidBodyModifier(entity);

            // 撃破特攻の初期設定 (全モブ一定)
            var defeatBonusAttr = entity.getAttribute(ModAttributes.DEFEAT_BONUS);
            if (defeatBonusAttr != null && defeatBonusAttr.getBaseValue() == 1.0) {
                defeatBonusAttr.setBaseValue(1.0);
            }
        }
    }

    private static void updateMaxToughness(LivingEntity entity) {
        var maxToughnessAttr = entity.getAttribute(ModAttributes.MAX_TOUGHNESS);
        if (maxToughnessAttr != null) {
            // 下限と上限の間にクランプする
            double finalToughness = entity.getMaxHealth() * 0.8;
            if (finalToughness < Config.minToughnessFloor) {
                finalToughness = Config.minToughnessFloor;
            } else if (finalToughness > Config.maxToughnessCap) {
                finalToughness = Config.maxToughnessCap;
            }
            maxToughnessAttr.setBaseValue(finalToughness);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;

        // 撃破状態中は何もしない
        if (entity.hasEffect(ModEffects.defeated)) return;

        // 受けたダメージを靭性ゲージに蓄積 (基本 10%)
        // ダミーの場合はダメージが0にされるため、元のダメージを参照する
        double damageTaken = event.getNewDamage();
        if (entity.getName().getString().equals("dummy") && damageTaken <= 0) {
            damageTaken = event.getOriginalDamage();
        }

        double baseRate = 0.3;
        
        // 攻撃側の「削靭ボーナス」を参照
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            // 斧系やメイスの場合はさらにボーナスを加算
            ItemStack weapon = event.getSource().getWeaponItem();
            if (Objects.nonNull(weapon)) {
                if (weapon.is(ItemTags.AXES) || weapon.is(Items.MACE)) {
                    baseRate += 0.5;
                }
            }
            baseRate += attacker.getAttributeValue(ModAttributes.TOUGHNESS_REDUCTION_BONUS);
        }
        
        double toughnessDamage = damageTaken * baseRate;

        if (toughnessDamage <= 0) return;

        CompoundTag data = entity.getPersistentData();
        double currentToughness = data.getDouble(NBT_TOUGHNESS_ACCUMULATION);
        double maxToughness = entity.getAttributeValue(ModAttributes.MAX_TOUGHNESS);

        double nextToughness = currentToughness + toughnessDamage;

        if (nextToughness >= maxToughness) {
            triggerDefeat(entity, event.getSource().getEntity());
            data.putDouble(NBT_TOUGHNESS_ACCUMULATION, 0);
        } else {
            data.putDouble(NBT_TOUGHNESS_ACCUMULATION, nextToughness);
        }

        // クライアントへ同期
        StatusEffectManager.syncToAllTracking(entity);
    }

    public static void syncToClient(LivingEntity target, net.minecraft.server.level.ServerPlayer player) {
        CompoundTag data = target.getPersistentData();
        float toughness = (float) data.getDouble(NBT_TOUGHNESS_ACCUMULATION);
        float maxToughness = (float) target.getAttributeValue(ModAttributes.MAX_TOUGHNESS);
        float laceration = data.getFloat(NBT_LACERATION_ACCUMULATION);
        float weakness = data.getFloat(NBT_WEAKNESS_ACCUMULATION);

        int lacerationLevel = 0;
        int lacerationDuration = 0;
        if (target.hasEffect(ModEffects.laceration)) {
            var effect = target.getEffect(ModEffects.laceration);
            lacerationLevel = effect.getAmplifier() + 1;
            lacerationDuration = effect.getDuration();
        }

        int weaknessLevel = 0;
        int weaknessDuration = 0;
        if (target.hasEffect(ModEffects.weakness_status)) {
            var effect = target.getEffect(ModEffects.weakness_status);
            weaknessLevel = effect.getAmplifier() + 1;
            weaknessDuration = effect.getDuration();
        }

        PacketDistributor.sendToPlayer(player, new EntityStatusSyncPacket(target.getId(), toughness, maxToughness, laceration, weakness, lacerationLevel, weaknessLevel, lacerationDuration, weaknessDuration));
    }

    private static void triggerDefeat(LivingEntity entity, net.minecraft.world.entity.Entity attackerSource) {
        // 撃破状態にする (5秒間 = 100tick)
        entity.addEffect(new MobEffectInstance(ModEffects.defeated, 100, 0));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,100, 5));
        entity.addEffect(new MobEffectInstance(ModEffects.laceration, 100, 2));

        // 演出
        if (entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, entity.getX(), entity.getY() + 1, entity.getZ(), 5, 0.5, 0.5, 0.5, 0.1);
            serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5f, 0.5f);
            serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WITHER_BREAK_BLOCK, SoundSource.HOSTILE, 1.0f, 0.8f);
        }

        // 撃破特攻に応じたダメージを与える
        // アタッカーの「撃破特攻」を参照
        double bonus = 1.0;
        if (attackerSource instanceof LivingEntity attacker) {
            bonus = attacker.getAttributeValue(ModAttributes.DEFEAT_BONUS);
        }

        // 基本ダメージ: 最大HPの 10% * 撃破特攻
        float defeatDamage = (float) (entity.getMaxHealth() * 0.1 * bonus);
        entity.hurt(entity.damageSources().generic(), defeatDamage);
    }

    @SubscribeEvent
    public static void onLivingTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (entity.level().isClientSide) return;

        // 1秒ごとに全トラッキングプレイヤーへ同期 (インジケータ更新用)
        if (entity.tickCount % 20 == 0) {
            StatusEffectManager.syncToAllTracking(entity);
        }

        // 撃破状態の制限 (移動不能にする)
        if (entity.hasEffect(ModEffects.defeated)) {
            entity.setDeltaMovement(0, entity.getDeltaMovement().y, 0);
            if (entity instanceof net.minecraft.world.entity.Mob mob) {
                if (!mob.isNoAi()) {
                    mob.setNoAi(true);
                    entity.getPersistentData().putBoolean("hardmore_was_defeated", true);
                }
            }
        } else {
            // 撃破状態が終わった時にNoAIを解除する処理
            if (entity instanceof net.minecraft.world.entity.Mob mob && mob.isNoAi()) {
                if (entity.getPersistentData().getBoolean("hardmore_was_defeated")) {
                    mob.setNoAi(false);
                    entity.getPersistentData().putBoolean("hardmore_was_defeated", false);

                    // 撃破終了時にゲージを同期（0に戻ったことを明示）
                    StatusEffectManager.syncToAllTracking(entity);
                }
            }
        }        
        // エフェクト開始時にフラグを立てる
        if (entity.hasEffect(ModEffects.defeated) && !entity.getPersistentData().getBoolean("hardmore_was_defeated")) {
            entity.getPersistentData().putBoolean("hardmore_was_defeated", true);
        }
    }
}
