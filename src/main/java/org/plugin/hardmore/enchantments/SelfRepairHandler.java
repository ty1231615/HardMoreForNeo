package org.plugin.hardmore.enchantments;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.plugin.hardmore.Hardmore;

@EventBusSubscriber(modid = Hardmore.MODID)
public class SelfRepairHandler {

    @SubscribeEvent
    public static void onLivingTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (entity.level().isClientSide) return;

        // 1秒に1回チェック (20 ticks)
        if (entity.tickCount % 20 == 0) {
            var registry = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            var key = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "self_repair"));
            var enchantment = registry.getHolder(key);
            
            if (enchantment.isPresent()) {
                for (ItemStack armor : entity.getArmorSlots()) {
                    if (armor.isEmpty() || !armor.isDamageableItem() || armor.getDamageValue() <= 0) continue;

                    int level = armor.getEnchantmentLevel(enchantment.get());
                    if (level > 0) {
                        // 回復間隔をレベルに応じて調整 (例: レベル1=10秒, レベル2=5秒, レベル3=2秒)
                        int interval;
                        switch (level) {
                            case 1: interval = 200; break; // 10s
                            case 2: interval = 100; break; // 5s
                            case 3: interval = 40; break;  // 2s
                            default: interval = 20; break; // 1s
                        }

                        if (entity.tickCount % interval == 0) {
                            // 耐久値を1回復
                            armor.setDamageValue(Math.max(0, armor.getDamageValue() - 1));
                        }
                    }
                }
            }
        }
    }
}
