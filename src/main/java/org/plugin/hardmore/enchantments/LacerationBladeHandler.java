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
public class LacerationBladeHandler {

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide) return;

        // 攻撃側がエンティティであり、かつそのメインハンドにエンチャントがあるかチェック
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            ItemStack weapon = attacker.getMainHandItem();
            
            int level = getLacerationBladeLevel(attacker, weapon);
            if (level > 0) {
                // ダメージの 100% 〜 200% を蓄積値として付与
                // レベル 1=100%, 2=150%, 3=200%
                float damage = event.getNewDamage();
                double amount = damage * (0.50 + (level * 0.50));
                
                ServerPlayer syncPlayer = attacker instanceof ServerPlayer sp ? sp : null;
                
                // 被攻撃者に裂傷値を蓄積 (生数値を蓄積し、HPに応じた閾値で判定)
                StatusEffectManager.applyAccumulation(event.getEntity(), amount, StatusEffectManager.StatusType.LACERATION, syncPlayer);
            }
        }
    }

    private static int getLacerationBladeLevel(LivingEntity entity, ItemStack stack) {
        var registry = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var key = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "laceration_blade"));
        var enchantment = registry.getHolder(key);
        if (enchantment.isEmpty()) return 0;
        return stack.getEnchantmentLevel(enchantment.get());
    }
}
