package org.plugin.hardmore.items;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.plugin.hardmore.Config;
import org.plugin.hardmore.EntityPatchHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TrialKeyItem extends Item {
    public TrialKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            int currentMaxLevel = Config.bossLevelCap;
            
            // 試練のモブを選択
            EntityType<?> randomType = getRandomHostileType(serverLevel.getRandom(), currentMaxLevel);
            
            if (randomType != null) {
                Mob mob = (Mob) randomType.spawn(serverLevel, player.blockPosition().above(), MobSpawnType.SPAWN_EGG);
                if (mob != null) {
                    // 現在の最大レベルに設定
                    EntityPatchHandler.setupBoss(mob, serverLevel, currentMaxLevel);
                    mob.addTag("hardmore_trial_boss");
                    
                    player.displayClientMessage(Component.literal("試練が開始されました！ Lv." + currentMaxLevel + " のボスを倒してください。"), true);
                    
                    if (!player.getAbilities().instabuild) {
                        itemstack.shrink(1);
                    }
                    return InteractionResultHolder.consume(itemstack);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
    }

    private EntityType<?> getRandomHostileType(net.minecraft.util.RandomSource random, int level) {
        List<EntityType<?>> hostiles = new ArrayList<>();
        hostiles.add(EntityType.WITCH);
        hostiles.add(EntityType.ZOMBIE);
        hostiles.add(EntityType.SKELETON);
        hostiles.add(EntityType.HUSK);
        hostiles.add(EntityType.STRAY);

        if (level >= 500) {
            hostiles.add(EntityType.WITHER_SKELETON);
        }
        if (level >= 1000) {
            hostiles.add(EntityType.WARDEN);
        }
        if (level >= 1500) {
            hostiles.add(EntityType.EVOKER);
        }
        return hostiles.get(random.nextInt(hostiles.size()));
    }
}
