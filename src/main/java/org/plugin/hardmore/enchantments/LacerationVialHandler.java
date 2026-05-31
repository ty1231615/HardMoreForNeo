package org.plugin.hardmore.enchantments;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.minecraft.server.level.ServerPlayer;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.utility.StatusEffectManager;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.minecraft.world.entity.projectile.Projectile;

@EventBusSubscriber(modid = Hardmore.MODID)
public class LacerationVialHandler {

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide) return;

        // 攻撃が飛び道具（矢など）によるものかチェック
        if (event.getSource().getDirectEntity() instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity owner) {
            ItemStack weapon = owner.getMainHandItem(); // 基本的に弓などの武器をチェック

            int level = getLacerationVialLevel(owner, weapon);
            if (level > 0) {
                // 与えたダメージの 100% 〜 200% を蓄積値として加算
                // レベル1=100%, 2=150%, 3=200%
                float damage = event.getNewDamage();
                double amount = damage * (0.50 + (level * 0.50));
                
                ServerPlayer syncPlayer = owner instanceof ServerPlayer sp ? sp : null;
                
                // 被攻撃者に裂傷値を蓄積
                StatusEffectManager.applyAccumulation(event.getEntity(), amount, StatusEffectManager.StatusType.LACERATION, syncPlayer);
            }
        }
    }

    private static int getLacerationVialLevel(LivingEntity entity, ItemStack stack) {

        var registry = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var key = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "laceration_vial"));
        var enchantment = registry.getHolder(key);
        if (enchantment.isEmpty()) return 0;
        return stack.getEnchantmentLevel(enchantment.get());
    }
}
