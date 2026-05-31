package org.plugin.hardmore.items;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.effects.ModEffects;

import net.minecraft.world.effect.MobEffects;

public class ModPotions {
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, Hardmore.MODID);

    public static final DeferredHolder<Potion, Potion> BERSERKER = POTIONS.register("berserker",
            () -> new Potion(new MobEffectInstance(ModEffects.berserker, 3600, 0))); // 3 minutes

    public static final DeferredHolder<Potion, Potion> LONG_BERSERKER = POTIONS.register("long_berserker",
            () -> new Potion(new MobEffectInstance(ModEffects.berserker, 9600, 0))); // 8 minutes

    public static final DeferredHolder<Potion, Potion> STRONG_BERSERKER = POTIONS.register("strong_berserker",
            () -> new Potion(new MobEffectInstance(ModEffects.berserker, 1800, 1))); // 1.5 minutes, Level 2

    public static final DeferredHolder<Potion, Potion> RESISTANCE = POTIONS.register("resistance",
            () -> new Potion(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 3600, 0))); // 3 minutes

    public static final DeferredHolder<Potion, Potion> LONG_RESISTANCE = POTIONS.register("long_resistance",
            () -> new Potion(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 9600, 0))); // 8 minutes

    public static final DeferredHolder<Potion, Potion> STRONG_RESISTANCE = POTIONS.register("strong_resistance",
            () -> new Potion(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1800, 1))); // 1.5 minutes, Level 2

    public static void register(IEventBus eventBus) {
        POTIONS.register(eventBus);
    }
}
