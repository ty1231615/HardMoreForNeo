package org.plugin.hardmore.items;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.items.machingun.MachingunItem;
import org.plugin.hardmore.items.sniper.SniperItem;

import java.util.function.Supplier;

public class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Hardmore.MODID);

    public static final String SNIPER_NAMESPACE = "sniper";
    public static final String MACHINGUN_NAMESPACE = "machingun";
    public static final String BOSSIFIER_NAMESPACE = "bossifier";
    public static final String MOB_FIGHTER_NAMESPACE = "mob_fighter";
    public static final String MISSILE_LAUNCHER_NAMESPACE = "missile_launcher";
    public static final String LAST_PRISM_NAMESPACE = "last_prism";
    public static final String TRIAL_KEY_NAMESPACE = "trial_key";
    public static final String ASTRAL_KEY_NAMESPACE = "astral_key";
    public static final String PURIFICATION_STAR_NAMESPACE = "purification_star";

    public static final Supplier<Item> SNIPER = ITEMS.register(SNIPER_NAMESPACE, () -> new SniperItem(new Item.Properties().attributes(ItemAttributeModifiers.builder().add(Attributes.MOVEMENT_SPEED, new AttributeModifier(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, SNIPER_NAMESPACE), -0.02, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build()).durability(13).rarity(Rarity.EPIC).stacksTo(1)));
    public static final Supplier<Item> MACHINGUN = ITEMS.register(MACHINGUN_NAMESPACE,() -> new MachingunItem(new Item.Properties().stacksTo(1).durability(41).rarity(Rarity.EPIC)));
    public static final Supplier<Item> BOSSIFIER = ITEMS.register(BOSSIFIER_NAMESPACE, () -> new BossifyItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final Supplier<Item> MOB_FIGHTER = ITEMS.register(MOB_FIGHTER_NAMESPACE, () -> new MobFighterItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final Supplier<Item> MISSILE_LAUNCHER = ITEMS.register(MISSILE_LAUNCHER_NAMESPACE, () -> new MissileLauncherItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final Supplier<Item> LAST_PRISM = ITEMS.register(LAST_PRISM_NAMESPACE, () -> new LastPrismItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final Supplier<Item> TRIAL_KEY = ITEMS.register(TRIAL_KEY_NAMESPACE, () -> new TrialKeyItem(new Item.Properties().stacksTo(64).rarity(Rarity.EPIC)));
    public static final Supplier<Item> ASTRAL_KEY = ITEMS.register(ASTRAL_KEY_NAMESPACE, () -> new AstralKeyItem(new Item.Properties()));
    public static final Supplier<Item> PURIFICATION_STAR = ITEMS.register(PURIFICATION_STAR_NAMESPACE, () -> new PurificationStarItem(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));

    public static void register(IEventBus bus) { ITEMS.register(bus); }

}
