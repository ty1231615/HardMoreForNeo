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
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import org.plugin.hardmore.EntityPatchHandler;

public class AstralKeyItem extends Item {
    public AstralKeyItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            // ウィザーをスポーンさせる
            Mob mob = (Mob) EntityType.WITHER.spawn(serverLevel, player.blockPosition().above(3), MobSpawnType.SPAWN_EGG);
            if (mob != null) {
                // レベル100,000に設定
                EntityPatchHandler.setupBoss(mob, serverLevel, 100000);
                mob.addTag("hardmore_astral_boss");
                mob.setPersistenceRequired(); // デスポーン防止
                
                player.displayClientMessage(Component.literal("極限の異相が開かれた... Lv.100,000 のウィザーが現れた！"), true);
                
                if (!player.getAbilities().instabuild) {
                    itemstack.shrink(1);
                }
                return InteractionResultHolder.consume(itemstack);
            }
        }
        return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
    }
}
