package org.plugin.hardmore;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.JukeboxSong;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;

public class HardmoreSound {

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(
            Registries.SOUND_EVENT, Hardmore.MODID
    );

    public static final Holder<SoundEvent> STARTLIGHT_ECHO = register("starlight_echo");
    public static final ResourceKey<JukeboxSong> STARLIGHT_ECHO_JUKEBOX_SONG = createSong("starlight_echo");
    public static final Holder<SoundEvent> LYGUS_BOSS_THEME = register("lygus_boss_theme_extends");
    public static final ResourceKey<JukeboxSong> LYGUS_BOSS_THEME_JUKEBOX_SONG = createSong("lygus_boss_theme_extends");
    public static final Holder<SoundEvent> FROZEN_TIDES = register("frozen_tides");
    public static final ResourceKey<JukeboxSong> FROZEN_TIDES_JUKEBOX_SONG = createSong("frozen_tides");
    public static final Holder<SoundEvent> PROI_PROI = register("proi_proi");
    public static final ResourceKey<JukeboxSong> PROI_PROI_JUKEBOX_SONG = createSong("proi_proi");
    public static final Holder<SoundEvent> FLAME_REAVER_DAWN_DENIED = register("flame_reaver_dawn_denied");
    public static final ResourceKey<JukeboxSong> FLAME_REAVER_DAWN_DENIED_JUKEBOX_SONG = createSong("flame_reaver_dawn_denied");
    public static final Holder<SoundEvent> FLAME_REAVER_OF_THE_DEEPEST_DARK = register("flame_reaver_of_the_deepest_dark");
    public static final ResourceKey<JukeboxSong> FLAME_REAVER_OF_THE_DEEPEST_DARK_JUKEBOX_SONG = createSong("flame_reaver_of_the_deepest_dark");
    public static final Holder<SoundEvent> FLARES_OF_THE_BLAZING_SUN = register("flares_of_the_blazing_sun");
    public static final ResourceKey<JukeboxSong> FLARES_OF_THE_BLAZING_SUN_JUKEBOX_SONG = createSong("flares_of_the_blazing_sun");
    public static final Holder<SoundEvent> DA_CAPO = register("da_capo");
    public static final ResourceKey<JukeboxSong> DA_CAPO_JUKEBOX_SONG = createSong("da_capo");
    public static final Holder<SoundEvent> ZZZ_ENDLESS_CONSTRUCTION_DAYS = register("endless_construction_days");
    public static final ResourceKey<JukeboxSong> ZZZ_ENDLESS_CONSTRUCTION_DAYS_JUKEBOX_SONG = createSong("endless_construction_days");
    public static final Holder<SoundEvent> ORIGINAL_ME = register("original_me");
    public static final ResourceKey<JukeboxSong> ORIGINAL_ME_JUKEBOX_SONG = createSong("original_me");
    public static final Holder<SoundEvent> ORIGINAL_ME_FIRST_TAKE = register("original_me_1st_take");
    public static final ResourceKey<JukeboxSong> ORIGINAL_ME_FIRST_TAKE_JUKEBOX_SONG = createSong("original_me_1st_take");
    public static final Holder<SoundEvent> ZZZ_NOISE_REDUCTION_TEST = register("noise_reduction_test");
    public static final ResourceKey<JukeboxSong> ZZZ_NOISE_REDUCTION_TEST_JUKEBOX_SONG = createSong("noise_reduction_test");
    public static final Holder<SoundEvent> AQUILA_THE_SKY_TITAN = register("aquila_the_sky_titan");
    public static final ResourceKey<JukeboxSong> AQUILA_THE_SKY_TITAN_JUKEBOX_SONG = createSong("aquila_the_sky_titan");
    public static final Holder<SoundEvent> REBIRTH = register("rebirth");
    public static final ResourceKey<JukeboxSong> REBIRTH_JUKEBOX_SONG = createSong("rebirth");
    public static final Holder<SoundEvent> AGONY_CONVERGING_INTO_RIVER = register("agony_converging_into_river");
    public static final ResourceKey<JukeboxSong> AGONY_CONVERGING_INTO_RIVER_JUKEBOX_SONG = createSong("agony_converging_into_river");

    public static final Holder<SoundEvent> DRAGON_BGM_1 = register("dragon_bgm_1");
    public static final Holder<SoundEvent> DRAGON_BGM_2 = register("dragon_bgm_2");
    public static final Holder<SoundEvent> DRAGON_BGM_3 = register("dragon_bgm_3");

    public static ResourceKey<JukeboxSong> createSong(String name) {
        return ResourceKey.create(Registries.JUKEBOX_SONG, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, name));
    }

    private static Holder<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID,name),1000));
    }


    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }

    @OnlyIn(Dist.CLIENT)
    public static class ClientSoundHandler {
        private static SoundInstance currentDragonBGM = null;
        private static int currentTrackId = 0;
        private static boolean fatalisFlameActive = false;
        private static int fatalisFlameType = 0;
        private static int fatalisFlameTimer = 0;

        public static void playDragonBGM(int track, boolean active) {
            Minecraft mc = Minecraft.getInstance();
            if (active) {
                // すでに同じトラックが再生中かつ、まだ再生が終わっていない場合は何もしない
                if (currentTrackId == track && currentDragonBGM != null && mc.getSoundManager().isActive(currentDragonBGM)) {
                    return;
                }

                if (currentDragonBGM != null) {
                    mc.getSoundManager().stop(currentDragonBGM);
                }

                Holder<SoundEvent> sound = switch (track) {
                    case 1 -> DRAGON_BGM_1;
                    case 2 -> DRAGON_BGM_2;
                    case 3 -> DRAGON_BGM_3;
                    default -> DRAGON_BGM_1;
                };
                
                currentTrackId = track;
                // global (位置によらない)、SoundSource.RECORDS (sounds.jsonと一致) で再生
                currentDragonBGM = new SimpleSoundInstance(
                        sound.value().getLocation(),
                        net.minecraft.sounds.SoundSource.RECORDS,
                        1.0F,
                        1.0F,
                        net.minecraft.util.RandomSource.create(),
                        false, // looping
                        0,
                        SoundInstance.Attenuation.NONE,
                        0.0D, 0.0D, 0.0D,
                        true // relative (global)
                );
                mc.getSoundManager().play(currentDragonBGM);
            } else {
                if (currentDragonBGM != null) {
                    mc.getSoundManager().stop(currentDragonBGM);
                    currentDragonBGM = null;
                    currentTrackId = 0;
                }
            }
        }

        public static void tick() {
            if (fatalisFlameTimer > 0) {
                fatalisFlameTimer--;
                if (fatalisFlameTimer == 0) {
                    fatalisFlameActive = false;
                }
            }
        }

        public static void setFatalisFlameActive(boolean active, int duration, int type) {
            fatalisFlameActive = active;
            fatalisFlameType = type;
            fatalisFlameTimer = active ? duration : 0;
        }

        public static boolean isFatalisFlameActive() {
            return fatalisFlameActive;
        }

        public static int getFatalisFlameType() {
            return fatalisFlameType;
        }

        public static int getFatalisFlameTimer() {
            return fatalisFlameTimer;
        }
    }
}

