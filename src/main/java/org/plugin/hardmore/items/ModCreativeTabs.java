package org.plugin.hardmore.items;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.plugin.hardmore.Hardmore;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Hardmore.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> HARDMORE_TAB = CREATIVE_MODE_TABS.register("hardmore_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.hardmore_tab"))
            .icon(() -> new ItemStack(ModItems.SNIPER.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.SNIPER.get());
                output.accept(ModItems.MACHINGUN.get());
                output.accept(ModItems.LAST_PRISM.get());
                output.accept(ModItems.BOSSIFIER.get());
                output.accept(ModItems.MOB_FIGHTER.get());
                output.accept(ModItems.MISSILE_LAUNCHER.get());
                output.accept(ModItems.TRIAL_KEY.get());
                output.accept(ModItems.ASTRAL_KEY.get());
                output.accept(ModItems.PURIFICATION_STAR.get());
            }).build());

    /*
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> HARDMORE_MUSIC_TAB = CREATIVE_MODE_TABS.register("hardmore_music_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.hardmore_music_tab"))
            .icon(() -> new ItemStack(Hardmore.STARLIGHT_ECHO_MUSIC_DISK.get()))
            .displayItems((parameters, output) -> {
                output.accept(Hardmore.STARLIGHT_ECHO_MUSIC_DISK.get());
                output.accept(Hardmore.LYGUS_BOSS_THEME_MUSIC_DISK.get());
                output.accept(Hardmore.FROZEN_TIDES_MUSIC_DISK.get());
                output.accept(Hardmore.PROI_PROI_MUSIC_DISK.get());
                output.accept(Hardmore.FLAME_REAVER_DAWN_DENIED_MUSIC_DISK.get());
                output.accept(Hardmore.FLAME_REAVER_OF_THE_DEEPEST_DARK_MUSIC_DISK.get());
                output.accept(Hardmore.FLARES_OF_THE_BLAZING_SUN_MUSIC_DISK.get());
                output.accept(Hardmore.DA_CAPO_MUSIC_DISK.get());
                output.accept(Hardmore.ZZZ_ENDLESS_CONSTRUCTION_DAYS_MUSIC_DISK.get());
                output.accept(Hardmore.ORIGINAL_ME_MUSIC_DISK.get());
                output.accept(Hardmore.ORIGINAL_ME_FIRST_TAKE_MUSIC_DISK.get());
                output.accept(Hardmore.ZZZ_NOISE_REDUCTION_TEST_MUSIC_DISK.get());
                output.accept(Hardmore.AQUILA_THE_SKY_TITAN_MUSIC_DISK.get());
                output.accept(Hardmore.REBIRTH_MUSIC_DISK.get());
                output.accept(Hardmore.AGONY_CONVERGING_INTO_RIVER_MUSIC_DISK.get());
            }).build());

     */
    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
