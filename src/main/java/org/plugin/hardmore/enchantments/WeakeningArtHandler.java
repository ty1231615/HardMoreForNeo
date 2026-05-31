package org.plugin.hardmore.enchantments;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.utility.StatusEffectManager;

@EventBusSubscriber(modid = Hardmore.MODID)
public class WeakeningArtHandler {

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide) return;

        // 攻撃側（ソース）を確認
        if (event.getSource().getDirectEntity() instanceof LivingEntity attacker) {
            ItemStack weapon = attacker.getMainHandItem();
            
            int level = getWeakeningArtLevel(attacker, weapon);
            if (level > 0) {
                LivingEntity target = event.getEntity();
                // 蓄積値を与える (レベルに応じて蓄積量を調整: レベル1=15, 2=20, 3=25)
                double accumulation = 10.0 + (level * 5.0);
                
                ServerPlayer syncPlayer = attacker instanceof ServerPlayer sp ? sp : null;
                StatusEffectManager.applyAccumulation(target, accumulation, StatusEffectManager.StatusType.WEAKNESS, syncPlayer);
            }
        }
    }

    private static int getWeakeningArtLevel(LivingEntity entity, ItemStack stack) {
        var registry = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var key = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "weakening_art"));
        var enchantment = registry.getHolder(key);
        if (enchantment.isEmpty()) return 0;
        return stack.getEnchantmentLevel(enchantment.get());
    }
}
