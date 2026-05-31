package org.plugin.hardmore.enchantments;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.plugin.hardmore.Hardmore;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.minecraft.world.entity.projectile.Projectile;

@EventBusSubscriber(modid = Hardmore.MODID)
public class RapidFireHandler {

    private static final List<PendingShot> PENDING_SHOTS = new ArrayList<>();

    private record PendingShot(Player player, ItemStack bow, float power, int remainingShots, int nextShotTick) {}

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide) return;

        // 攻撃が飛び道具によるもので、その所有者がプレイヤーであるかチェック
        if (event.getSource().getDirectEntity() instanceof Projectile projectile && projectile.getOwner() instanceof Player player) {
            // 所有者が持っている弓（メインハンドまたはオフハンド）をチェック
            ItemStack bow = player.getMainHandItem();
            if (!(bow.getItem() instanceof BowItem)) {
                bow = player.getOffhandItem();
            }

            if (bow.getItem() instanceof BowItem) {
                int level = getRapidFireLevel(player, bow);
                if (level > 0) {
                    // レベルにつき1%のダメージを減少させる
                    float multiplier = 1.0f - (level * 0.01f);
                    event.setNewDamage(event.getNewDamage() * multiplier);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onArrowLoose(ArrowLooseEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;

        ItemStack bow = event.getBow();
        int level = getRapidFireLevel(player, bow);
        if (level <= 0) return;

        float power = BowItem.getPowerForTime(event.getCharge());
        if (power < 0.1F) return;

        // 最初の追加ショットを1tick後にスケジュール
        PENDING_SHOTS.add(new PendingShot(player, bow, power, level, 1));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<PendingShot> iterator = PENDING_SHOTS.iterator();
        List<PendingShot> toAdd = new ArrayList<>();

        while (iterator.hasNext()) {
            PendingShot shot = iterator.next();
            iterator.remove();

            if (shot.nextShotTick > 1) {
                toAdd.add(new PendingShot(shot.player, shot.bow, shot.power, shot.remainingShots, shot.nextShotTick - 1));
                continue;
            }

            // ショットの実行
            // 弓を持っていない（いずれの手にも持っていない）場合は終了
            boolean isHoldingBow = shot.player.getMainHandItem() == shot.bow || shot.player.getOffhandItem() == shot.bow;
            if (!isHoldingBow) {
                continue;
            }

            if (performShot(shot.player, shot.bow, shot.power)) {
                int nextRemaining = shot.remainingShots - 1;
                if (nextRemaining > 0) {
                    toAdd.add(new PendingShot(shot.player, shot.bow, shot.power, nextRemaining, 1));
                }
            }
            // 矢が足りないなどで失敗した場合はそのまま終了（ iterator.remove() 済み）
        }
        PENDING_SHOTS.addAll(toAdd);
    }

    private static boolean performShot(Player player, ItemStack bow, float power) {
        if (!player.isAlive()) return false;

        // 無限の確認
        var enchantmentRegistry = player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var infinityHolder = enchantmentRegistry.getHolderOrThrow(Enchantments.INFINITY);
        boolean hasInfinity = bow.getEnchantmentLevel(infinityHolder) > 0;
        boolean isCreative = player.getAbilities().instabuild;

        ItemStack ammoStack = player.getProjectile(bow);
        boolean noConsume = isCreative || (hasInfinity && ammoStack.is(Items.ARROW));

        if (ammoStack.isEmpty()) {
            if (isCreative) {
                ammoStack = new ItemStack(Items.ARROW);
            } else {
                return false; // 矢を消費できない場合は終了
            }
        }

        if (ammoStack.getItem() instanceof ArrowItem arrowItem) {
            AbstractArrow abstractArrow = arrowItem.createArrow(player.level(), ammoStack, player, bow);
            
            float inaccuracy = 1.0F + (float)player.getRandom().nextGaussian() * 0.1f;
            abstractArrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power * 3.0F, inaccuracy);
            
            if (power == 1.0F) {
                abstractArrow.setCritArrow(true);
            }

            if (!noConsume) {
                ammoStack.shrink(1);
                if (ammoStack.isEmpty()) {
                    player.getInventory().removeItem(ammoStack);
                }
            } else {
                // 矢が消費されない場合（無限など）、追加で放たれた矢は拾えないように設定
                abstractArrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }

            player.level().addFreshEntity(abstractArrow);
            
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F / (player.level().getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
            
            return true;
        }

        return false;
    }

    private static int getRapidFireLevel(Player player, ItemStack bow) {
        var registry = player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var rapidFireKey = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "rapid_fire"));
        var enchantment = registry.getHolder(rapidFireKey);
        if (enchantment.isEmpty()) return 0;
        return bow.getEnchantmentLevel(enchantment.get());
    }
}
