package org.plugin.hardmore.enchantments;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.plugin.hardmore.Hardmore;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.SwordItem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.EquipmentSlotGroup;
import org.plugin.hardmore.ModAttributes;

@EventBusSubscriber(modid = Hardmore.MODID)
public class PolishingArtHandler {

    private static final String NBT_POLISHING_PROGRESS = "hardmore_polishing_progress";
    private static final String NBT_POLISH_GRACE = "hardmore_polish_grace";
    private static final ResourceLocation SHARPENED_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "sharpened_bonus");
    private static final int BASE_POLISH_TIME = 100; // 5 seconds (100 ticks)

    @SubscribeEvent
    public static void onAttack(PlayerInteractEvent.LeftClickBlock event) {
        interruptPolishing(event.getEntity());
    }

    @SubscribeEvent
    public static void onAttackEntity(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        interruptPolishing(event.getEntity());
    }

    private static void interruptPolishing(Player player) {
        if (player != null && !player.level().isClientSide) {
            player.getPersistentData().putInt(NBT_POLISH_GRACE, 0);
            resetProgress(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;

        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || !isSharpWeapon(stack)) {
            resetProgress(player);
            return;
        }

        int grace = player.getPersistentData().getInt(NBT_POLISH_GRACE);
        
        if (grace > 0) {
            player.getPersistentData().putInt(NBT_POLISH_GRACE, grace - 1);
            
            int artLevel = getEnchantmentLevel(player, stack, "polishing_art");
            int artisanLevel = getEnchantmentLevel(player, stack, "polishing_artisan");

            int progress = player.getPersistentData().getInt(NBT_POLISHING_PROGRESS);
            int requiredTime = BASE_POLISH_TIME + (artisanLevel * 20);

            int increment = 1;
            if (artLevel == 2) increment = 2;
            else if (artLevel >= 3) increment = 4;
            
            progress += increment;

            if (player.tickCount % 5 == 0) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.5f, 1.5f + (player.getRandom().nextFloat() * 0.5f));
                if (player.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.2, 0.2, 0.2, 0.1);
                }
            }

            if (progress >= requiredTime) {
                completePolishing(player, stack, artisanLevel);
                resetProgress(player);
                player.getPersistentData().putInt(NBT_POLISH_GRACE, 0);
            } else {
                player.getPersistentData().putInt(NBT_POLISHING_PROGRESS, progress);
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("研磨中... " + (progress * 100 / requiredTime) + "%"), true);
                }
            }
        } else {
            if (player.getPersistentData().getInt(NBT_POLISHING_PROGRESS) > 0) {
                resetProgress(player);
            }
        }
    }

    private static void completePolishing(Player player, ItemStack stack, int artisanLevel) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
        if (player instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("msg.hardmore.sharpened"), true);
        }
        
        double amount = 0.1 + (artisanLevel * 0.05);
        applySharpenedAttribute(player, stack, amount);
        
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(), 5, 0.1, 0.1, 0.1, 0.1);
        }
    }

    private static void applySharpenedAttribute(Player player, ItemStack stack, double amount) {
        // 1.21 では属性を更新すると攻撃クールタイムがリセットされる場合があるため
        // クールタイム情報を保持するか、あるいは極力更新を最小限にする。
        ItemAttributeModifiers current = stack.getAttributeModifiers();
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        
        // 既存の属性をコピー
        for (ItemAttributeModifiers.Entry entry : current.modifiers()) {
            if (!entry.modifier().id().equals(SHARPENED_MODIFIER_ID)) {
                builder.add(entry.attribute(), entry.modifier(), entry.slot());
            }
        }
        
        // 切れ味ボーナスの追加
        if (amount > 0.001) {
            builder.add(ModAttributes.SHARPNESS, new AttributeModifier(SHARPENED_MODIFIER_ID, amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        }
        
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (event.getSource().getEntity() instanceof Player player) {
            ItemStack stack = player.getMainHandItem();
            if (!stack.isEmpty() && isSharpWeapon(stack)) {
                // 安全に属性値を取得 (登録されていない場合は 0.0 になる)
                try {
                    double sharpness = player.getAttributeValue(ModAttributes.SHARPNESS);
                    if (sharpness > 0) {
                        event.setNewDamage((float) (event.getNewDamage() * (1.0 + sharpness)));
                        if (player.level() instanceof ServerLevel level) {
                            level.sendParticles(ParticleTypes.ENCHANTED_HIT, event.getEntity().getX(), event.getEntity().getY() + 1.0, event.getEntity().getZ(), 10, 0.2, 0.2, 0.2, 0.1);
                        }
                    }
                } catch (Exception e) {
                    // 万が一属性が無くても攻撃自体は通す
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof Player player) {
            ItemStack stack = player.getMainHandItem();
            if (!stack.isEmpty() && isSharpWeapon(stack)) {
                // 攻撃完了後に減衰処理を行う (Preだと攻撃がキャンセルされる場合があるため)
                decaySharpenedAttribute(player, stack);
            }
        }
    }

    private static void decaySharpenedAttribute(Player player, ItemStack stack) {
        ItemAttributeModifiers current = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (current == null) return;

        double currentAmount = 0;
        boolean found = false;

        for (ItemAttributeModifiers.Entry entry : current.modifiers()) {
            if (entry.modifier().id().equals(SHARPENED_MODIFIER_ID)) {
                currentAmount = entry.modifier().amount();
                found = true;
                break;
            }
        }

        if (found) {
            double decayRate = 0.05;
            int sharpenerLevel = getEnchantmentLevel(player, stack, "sharpener");
            if (sharpenerLevel > 0) {
                decayRate = Math.max(0.01, 0.05 - (sharpenerLevel * 0.01));
            }

            double nextAmount = currentAmount * (1.0 - decayRate);
            if (nextAmount < 0.02) {
                nextAmount = 0.02;
            }
            // 減少が必要な場合のみアイテムを更新
            if (Math.abs(currentAmount - nextAmount) > 0.0001) {
                applySharpenedAttribute(player, stack, nextAmount);
            }
        }
    }

    private static void resetProgress(Player player) {
        player.getPersistentData().putInt(NBT_POLISHING_PROGRESS, 0);
    }

    private static boolean isSharpWeapon(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem;
    }

    private static int getEnchantmentLevel(LivingEntity entity, ItemStack stack, String name) {
        var registry = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var key = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, name));
        var enchantment = registry.getHolder(key);
        if (enchantment.isEmpty()) return 0;
        return stack.getEnchantmentLevel(enchantment.get());
    }
}
