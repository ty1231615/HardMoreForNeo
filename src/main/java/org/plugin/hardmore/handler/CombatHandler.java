package org.plugin.hardmore.handler;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.ModAttributes;

import java.util.Optional;

public class CombatHandler {

    public static boolean handleEvasion(LivingEntity entity, DamageSource source) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ENCHANTMENTS)) return false;
        
        double evasionRate = entity.getAttributeValue(ModAttributes.EVASION_RATE);
        if (evasionRate > 0 && entity.getRandom().nextDouble() * 100 < evasionRate) {
            if (entity.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + 1.0, entity.getZ(), 5, 0.3, 0.5, 0.3, 0.05);
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 2.0F);
            }
            if (entity instanceof Player player) {
                player.displayClientMessage(Component.translatable("msg.hardmore.evaded").withStyle(ChatFormatting.AQUA), true);
            }
            return true;
        }
        return false;
    }

    public static boolean handleParryAndBlock(LivingEntity entity, DamageSource source) {
        // 撃破状態中はパリィ不可
        if (entity.hasEffect(org.plugin.hardmore.effects.ModEffects.defeated)) {
            return false;
        }

        if (entity instanceof Player player && player.isBlocking()) {
            ItemStack shield = player.getUseItem();
            if (shield.is(Items.SHIELD)) {
                int useDuration = player.getTicksUsingItem();
                if (useDuration > 0 && useDuration <= 10) {
                    performParry(player, source, false);
                    return true;
                }
            }
        }

        var absoluteDefenseEnchantment = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "absolute_defense")));
        if (absoluteDefenseEnchantment.isPresent() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD)) {
            int totalLevel = 0;
            for (ItemStack armor : entity.getArmorSlots()) {
                totalLevel += armor.getEnchantmentLevel(absoluteDefenseEnchantment.get());
            }

            if (totalLevel > 0) {
                CompoundTag persistentData = entity.getPersistentData();
                int currentCooldown = persistentData.getInt("hardmore_absolute_defense_cooldown");

                if (currentCooldown <= 0) {
                    performParry(entity, source, true);
                    int maxCooldown = Math.max(20, 300 - (totalLevel * 20));
                    persistentData.putInt("hardmore_absolute_defense_cooldown", maxCooldown);
                    return true;
                }
            }
        }
        return false;
    }

    public static void performParry(LivingEntity entity, DamageSource source, boolean isAbsoluteDefense) {
        if (entity.level() instanceof ServerLevel level) {
            float pitch = 0.8F + entity.getRandom().nextFloat() * 0.4F;
            if (!isAbsoluteDefense) pitch = 1.0F;
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, pitch);
            level.sendParticles(ParticleTypes.FLASH, entity.getX(), entity.getY() + 1.0, entity.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
            if (isAbsoluteDefense) {
                level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + 1.0, entity.getZ(), 10, 0.3, 0.5, 0.3, 0.05);
            }
            if (!source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE) && source.getDirectEntity() instanceof LivingEntity attacker) {
                attacker.knockback(0.5, entity.getX() - attacker.getX(), entity.getZ() - attacker.getZ());
                attacker.hurtMarked = true;
            }
            if (entity instanceof Player player) {
                if (player.isUsingItem() && player.getUseItem().is(Items.SHIELD)) {
                    player.stopUsingItem();
                }
            }
        }
    }

    public static void handleAdaptation(LivingEntity entity, LivingEntity attacker) {
        var adaptationEnchantment = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "adaptation")));
        if (adaptationEnchantment.isPresent()) {
            int totalLevel = 0;
            for (ItemStack armor : entity.getArmorSlots()) {
                totalLevel += armor.getEnchantmentLevel(adaptationEnchantment.get());
            }

            if (totalLevel > 0) {
                CompoundTag persistentData = entity.getPersistentData();
                ListTag adaptationList = persistentData.getList("hardmore_adaptation", 10);
                
                String attackerUUID = attacker.getUUID().toString();
                int foundIndex = -1;
                for (int i = 0; i < adaptationList.size(); i++) {
                    if (adaptationList.getCompound(i).getString("uuid").equals(attackerUUID)) {
                        foundIndex = i;
                        break;
                    }
                }

                CompoundTag attackerData;
                if (foundIndex != -1) {
                    attackerData = adaptationList.getCompound(foundIndex);
                    int hits = attackerData.getInt("hits") + 1;
                    attackerData.putInt("hits", hits);
                } else {
                    attackerData = new CompoundTag();
                    attackerData.putString("uuid", attackerUUID);
                    attackerData.putInt("hits", 1);
                    adaptationList.add(attackerData);
                    while (adaptationList.size() > totalLevel) {
                        adaptationList.remove(0);
                    }
                }
                persistentData.put("hardmore_adaptation", adaptationList);
            }
        }
    }

    public static float applyAdaptationReduction(LivingEntity entity, LivingEntity attacker, float currentDamage) {
        var adaptationEnchantment = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "adaptation")));
        if (adaptationEnchantment.isEmpty()) return currentDamage;

        CompoundTag persistentData = entity.getPersistentData();
        ListTag adaptationList = persistentData.getList("hardmore_adaptation", 10);
        String attackerUUID = attacker.getUUID().toString();
        
        for (int i = 0; i < adaptationList.size(); i++) {
            CompoundTag data = adaptationList.getCompound(i);
            if (data.getString("uuid").equals(attackerUUID)) {
                int hits = data.getInt("hits");
                int steps = hits / 5;
                float reduction;
                if (steps <= 10) {
                    reduction = steps * 0.05F;
                } else {
                    reduction = 0.50F + (steps - 10) * 0.01F;
                }
                reduction = Math.min(0.80F, reduction);

                if (reduction > 0) {
                    if (entity instanceof Player player && hits % 5 == 0 && reduction <= 0.8F) {
                        player.displayClientMessage(Component.literal("[適応] ").withStyle(ChatFormatting.GOLD).append(Component.literal(attacker.getName().getString() + " への耐性が上昇しました (" + (int)(reduction * 100) + "%)").withStyle(ChatFormatting.WHITE)), true);
                    }
                    return currentDamage * (1.0F - reduction);
                }
                break;
            }
        }
        return currentDamage;
    }
}
