package org.plugin.hardmore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Neo's config APIs
@EventBusSubscriber(modid = Hardmore.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.BooleanValue LOG_DIRT_BLOCK = BUILDER.comment("Whether to log the dirt block on common setup").define("logDirtBlock", true);

    private static final ModConfigSpec.IntValue MAGIC_NUMBER = BUILDER.comment("A magic number").defineInRange("magicNumber", 42, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue BOSS_LEVEL_CAP = BUILDER.comment("Maximum level for bosses").defineInRange("bossLevelCap", 60, 1, 10000);

    public static final ModConfigSpec.IntValue MAX_ENCHANT_BOOK_DROP = BUILDER.comment("Maximum bosses drops enchant book").defineInRange("maxEnchantDrop", 100, 1, 10000);

    public static final ModConfigSpec.DoubleValue MIN_TOUGHNESS_FLOOR = BUILDER.comment("Minimum toughness value for entities").defineInRange("minToughnessFloor", 5.0, 0.0, 1000.0);

    public static final ModConfigSpec.DoubleValue MAX_TOUGHNESS_CAP = BUILDER.comment("Maximum toughness value for entities").defineInRange("maxToughnessCap", 200.0, 0.0, 100000.0);

    public static final ModConfigSpec.DoubleValue DEFAULT_DETECTION_RANGE = BUILDER.comment("Default detection range for monsters").defineInRange("defaultDetectionRange", 64.0, 16.0, 2048.0);

    public static final ModConfigSpec.ConfigValue<String> MAGIC_NUMBER_INTRODUCTION = BUILDER.comment("What you want the introduction message to be for the magic number").define("magicNumberIntroduction", "The magic number is... ");

    // a list of strings that are treated as resource locations for items
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER.comment("A list of items to log on common setup.").defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), Config::validateItemName);

    static final ModConfigSpec SPEC = BUILDER.build();

    public static boolean logDirtBlock = true;
    public static int magicNumber = 42;
    public static int bossLevelCap = 60;
    public static int maxEnchantDrop = 100;
    public static double minToughnessFloor = 5.0;
    public static double maxToughnessCap = 200.0;
    public static double defaultDetectionRange = 45.0;
    public static String magicNumberIntroduction = "The magic number is... ";
    public static Set<Item> items = Set.of(Items.IRON_INGOT);
    private static boolean isLoaded = false;

    private static boolean validateItemName(final Object obj) {
        if (!(obj instanceof String)) return false;
        ResourceLocation rl = ResourceLocation.tryParse((String) obj);
        return rl != null && BuiltInRegistries.ITEM.getOptional(rl).isPresent();
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        logDirtBlock = LOG_DIRT_BLOCK.get();
        magicNumber = MAGIC_NUMBER.get();
        bossLevelCap = BOSS_LEVEL_CAP.get();
        maxEnchantDrop = MAX_ENCHANT_BOOK_DROP.get();
        minToughnessFloor = MIN_TOUGHNESS_FLOOR.get();
        maxToughnessCap = MAX_TOUGHNESS_CAP.get();
        defaultDetectionRange = DEFAULT_DETECTION_RANGE.get();
        magicNumberIntroduction = MAGIC_NUMBER_INTRODUCTION.get();

        items = ITEM_STRINGS.get().stream().map(itemName -> {
            ResourceLocation rl = ResourceLocation.tryParse(itemName);
            return rl == null ? Items.AIR : BuiltInRegistries.ITEM.getOptional(rl).orElse(Items.AIR);
        }).collect(Collectors.toSet());
        isLoaded = true;
    }

    public static void save() {
        if (isLoaded) {
            BOSS_LEVEL_CAP.set(bossLevelCap);
            SPEC.save();
        }
    }
}
