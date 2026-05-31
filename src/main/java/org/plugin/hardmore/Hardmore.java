package org.plugin.hardmore;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.items.GunItem;
import org.plugin.hardmore.items.ModCreativeTabs;
import org.plugin.hardmore.network.EntityStatusSyncPacket;
import org.plugin.hardmore.network.ReloadPacket;
import org.plugin.hardmore.network.packet.DragonBGMPacket;
import org.plugin.hardmore.network.packet.DragonPositionSyncPacket;
import org.plugin.hardmore.network.packet.FatalisFlameActivePacket;
import org.plugin.hardmore.network.packet.FatalisParticlePacket;
import org.plugin.hardmore.network.packet.ParticleSpawnPacket;
import org.plugin.hardmore.network.packet.ScreenShakePacket;
import org.plugin.hardmore.effects.ModEffects;
import org.plugin.hardmore.items.ModItems;
import org.plugin.hardmore.items.ModPotions;
import org.plugin.hardmore.loot.ModLootModifiers;
import org.plugin.hardmore.network.packet.ComboSyncPacket;
import org.plugin.hardmore.network.packet.ForceLookPacket;
import org.plugin.hardmore.network.packet.PlayerAnimPacket;
import org.plugin.hardmore.network.packet.PlayerActionPacket;
import org.plugin.hardmore.network.packet.SlashEffectPacket;
import org.slf4j.Logger;

import org.plugin.hardmore.network.PacketHandler;

@Mod(Hardmore.MODID)
public class Hardmore {
    public static final String MODID = "hardmore";
    public static Hardmore INSTANCE;
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public Hardmore(IEventBus modEventBus, ModContainer modContainer) {
        INSTANCE = this;
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        modEventBus.addListener(this::commonSetup);
        ModCreativeTabs.register(modEventBus);
        ITEMS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        HardmoreSound.SOUND_EVENTS.register(modEventBus);
        ModAttributes.ATTRIBUTES.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModPotions.POTIONS.register(modEventBus);
        ModLootModifiers.LOOT_MODIFIER_SERIALIZERS.register(modEventBus);

        // クライアント側イベントの明示的な登録
        modEventBus.addListener(org.plugin.hardmore.client.ClientModEvents::registerRenderers);

        NeoForge.EVENT_BUS.register(this);
        modEventBus.addListener(PacketHandler::register);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Hardmore Common Setup");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("Hardmore Server Starting");
    }
}
