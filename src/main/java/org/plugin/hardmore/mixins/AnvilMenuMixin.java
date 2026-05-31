package org.plugin.hardmore.mixins;

import net.minecraft.core.Holder;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AnvilMenu.class)
public class AnvilMenuMixin {
    @Unique
    private final ThreadLocal<ItemEnchantments> hardmore$baseEnchants = new ThreadLocal<>();
    @Unique
    private final ThreadLocal<ItemEnchantments> hardmore$otherEnchants = new ThreadLocal<>();

    @ModifyConstant(method = "createResult", constant = @Constant(intValue = 40))
    private int hardmore$removeTooExpensiveLimit(int original) {
        return Integer.MAX_VALUE;
    }

    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I", ordinal = 0))
    private int hardmore$bypassLevelCap(int a, int b) {
        return a;
    }

    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;", ordinal = 0))
    private ItemEnchantments hardmore$captureBaseEnchants(ItemStack stack) {
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        hardmore$baseEnchants.set(enchants);
        return enchants;
    }

    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;", ordinal = 1))
    private ItemEnchantments hardmore$captureOtherEnchants(ItemStack stack) {
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        hardmore$otherEnchants.set(enchants);
        return enchants;
    }

    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/ItemEnchantments$Mutable;set(Lnet/minecraft/core/Holder;I)V"))
    private void hardmore$additiveMerge(ItemEnchantments.Mutable instance, Holder<Enchantment> holder, int combined) {
        ItemEnchantments base = hardmore$baseEnchants.get();
        ItemEnchantments other = hardmore$otherEnchants.get();
        
        int lvl1 = (base != null) ? base.getLevel(holder) : 0;
        int lvl2 = (other != null) ? other.getLevel(holder) : 0;
        
        instance.set(holder, lvl1 + lvl2);
    }
}
