package org.plugin.hardmore.mixins;

import net.minecraft.world.entity.animal.Fox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.UUID;

@Mixin(Fox.class)
public interface FoxAccessor {
    @Invoker("addTrustedUUID")
    void invokeAddTrustedUUID(UUID uuid);

    @Invoker("setSitting")
    void invokeSetSitting(boolean sitting);

    @Invoker("setSleeping")
    void invokeSetSleeping(boolean sleeping);

    @Invoker("canHoldItem")
    boolean invokeCanHoldItem(net.minecraft.world.item.ItemStack stack);

    @Invoker("pickUpItem")
    void invokeOnItemPickup(net.minecraft.world.entity.item.ItemEntity item);
}
