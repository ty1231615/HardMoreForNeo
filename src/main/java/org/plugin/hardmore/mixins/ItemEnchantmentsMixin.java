package org.plugin.hardmore.mixins;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemEnchantments.class)
public class ItemEnchantmentsMixin {
    @Redirect(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/Codec;intRange(II)Lcom/mojang/serialization/Codec;"))
    private static Codec<Integer> hardmore$modifyEnchantmentLevelLimit(int min, int max) {
        return Codec.intRange(min, 255);
    }

    @ModifyConstant(method = "*", constant = @Constant(intValue = 255))
    private static int hardmore$increaseLevelLimit(int original) {
        return 255;
    }
}
