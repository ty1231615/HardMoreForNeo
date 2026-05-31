package org.plugin.hardmore.items;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class MobFighterItem extends Item {
    public MobFighterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (target instanceof Mob targetMob) {
            CompoundTag playerData = player.getPersistentData();
            String firstMobUUID = playerData.getString("hardmore_mob_fighter_uuid");

            // Cancel forced combat if clicked on an already fighting mob
            if (targetMob.getPersistentData().contains("hardmore_forced_target")) {
                String otherIdStr = targetMob.getPersistentData().getString("hardmore_forced_target");
                targetMob.getPersistentData().remove("hardmore_forced_target");
                targetMob.setTarget(null);
                try {
                    UUID otherId = UUID.fromString(otherIdStr);
                    Entity other = ((ServerLevel) targetMob.level()).getEntity(otherId);
                    if (other instanceof Mob otherMob) {
                        otherMob.getPersistentData().remove("hardmore_forced_target");
                        otherMob.setTarget(null);
                    }
                } catch (Exception ignored) {}
                
                player.displayClientMessage(Component.literal("強制戦闘を解除しました: " + targetMob.getName().getString()).withStyle(ChatFormatting.YELLOW), true);
                playerData.remove("hardmore_mob_fighter_uuid");
                return InteractionResult.SUCCESS;
            }

            if (firstMobUUID.isEmpty()) {
                playerData.putString("hardmore_mob_fighter_uuid", targetMob.getStringUUID());
                player.displayClientMessage(Component.literal("1体目を登録しました: " + targetMob.getName().getString()).withStyle(ChatFormatting.GREEN), true);
            } else if (firstMobUUID.equals(targetMob.getStringUUID())) {
                playerData.remove("hardmore_mob_fighter_uuid");
                player.displayClientMessage(Component.literal("登録をキャンセルしました。").withStyle(ChatFormatting.YELLOW), true);
            } else {
                try {
                    UUID firstId = UUID.fromString(firstMobUUID);
                    Entity firstEntity = ((ServerLevel) targetMob.level()).getEntity(firstId);
                    if (firstEntity instanceof Mob firstMob && firstMob.isAlive()) {
                        firstMob.getPersistentData().putString("hardmore_forced_target", targetMob.getStringUUID());
                        targetMob.getPersistentData().putString("hardmore_forced_target", firstMob.getStringUUID());
                        
                        firstMob.setTarget(targetMob);
                        targetMob.setTarget(firstMob);
                        
                        player.displayClientMessage(Component.literal(firstMob.getName().getString() + " と " + targetMob.getName().getString() + " の戦闘を開始します！").withStyle(ChatFormatting.RED), true);
                    } else {
                        player.displayClientMessage(Component.literal("1体目のモブが見つかりません。このモブを1体目として登録します。").withStyle(ChatFormatting.RED), true);
                        playerData.putString("hardmore_mob_fighter_uuid", targetMob.getStringUUID());
                        return InteractionResult.SUCCESS;
                    }
                } catch (Exception e) {
                    playerData.putString("hardmore_mob_fighter_uuid", targetMob.getStringUUID());
                }
                playerData.remove("hardmore_mob_fighter_uuid");
            }
        }
        
        return InteractionResult.SUCCESS;
    }
}
