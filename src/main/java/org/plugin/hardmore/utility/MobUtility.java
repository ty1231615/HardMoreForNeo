package org.plugin.hardmore.utility;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public class MobUtility {

    public static <T extends Mob> T setupMob(T mob, String reason, ItemStack helmet, ItemStack chest, ItemStack legs, ItemStack boots, ItemStack mainhand, ItemStack offhand) {
        mob.setItemSlot(EquipmentSlot.HEAD, helmet);
        mob.setItemSlot(EquipmentSlot.CHEST, chest);
        mob.setItemSlot(EquipmentSlot.LEGS, legs);
        mob.setItemSlot(EquipmentSlot.FEET, boots);
        mob.setItemSlot(EquipmentSlot.MAINHAND, mainhand);
        mob.setItemSlot(EquipmentSlot.OFFHAND, offhand);
        if (reason != null) {
            mob.addTag(reason);
        }
        return mob;
    }

    public static void giveGunIfLucky(Mob entity, boolean loadedFromDisk, Supplier<Item> gunItem, double chance, float dropChance) {
        if (!loadedFromDisk && entity.level().getRandom().nextDouble() < chance) {
            entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(gunItem.get()));
            entity.setCanPickUpLoot(false);
            entity.setDropChance(EquipmentSlot.MAINHAND, dropChance);
        }
    }

    public static boolean hasSpecializedRole(Mob entity) {
        for (String tag : entity.getTags()) {
            if (tag.contains("_role_")) return true;
        }
        return false;
    }
}
