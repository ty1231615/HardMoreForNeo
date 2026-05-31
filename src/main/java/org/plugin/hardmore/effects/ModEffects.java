package org.plugin.hardmore.effects;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.plugin.hardmore.Hardmore;

import java.util.function.Supplier;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Hardmore.MODID);

    public static final Holder<MobEffect> adrenaline = EFFECTS.register("adrenaline",() -> new Adrenaline().withSoundOnAdded(SoundEvents.ENDER_DRAGON_AMBIENT));
    public static final Holder<MobEffect> berserker = EFFECTS.register("berserker", BerserkerEffect::new);
    public static final Holder<MobEffect> laceration = EFFECTS.register("laceration", LacerationEffect::new);
    public static final Holder<MobEffect> weakness_status = EFFECTS.register("weakness_status", WeaknessStatusEffect::new);
    public static final Holder<MobEffect> defeated = EFFECTS.register("defeated", DefeatedEffect::new);

    public static void register (IEventBus eventBus) {
        EFFECTS.register(eventBus);
    }
}
