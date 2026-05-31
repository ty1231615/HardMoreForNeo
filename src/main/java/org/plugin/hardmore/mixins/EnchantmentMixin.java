package org.plugin.hardmore.mixins;

import net.minecraft.core.HolderSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {

    /**
     * @author hardmore
     * @reason Remove enchantment compatibility limit by returning an empty exclusive set
     */
    @Inject(method = "exclusiveSet", at = @At("HEAD"), cancellable = true)
    public void hardmore$exclusiveSet(CallbackInfoReturnable<HolderSet<Enchantment>> cir) {
        cir.setReturnValue(HolderSet.direct());
    }

    /**
     * @author hardmore
     * @reason Allow any enchantment on any item
     */
    @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
    public void hardmore$canEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }
}
