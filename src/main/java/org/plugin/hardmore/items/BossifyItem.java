package org.plugin.hardmore.items;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.plugin.hardmore.EntityPatchHandler;

public class BossifyItem extends Item {
    public BossifyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        // クライアントサイドでは何もしない
        if (target.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (target instanceof Mob mob) {
            // すでにボスかチェック
            boolean isAlreadyBoss = false;
            for (String tag : mob.getTags()) {
                if (tag.startsWith("hardmore_boss_level_")) {
                    isAlreadyBoss = true;
                    break;
                }
            }

            if (!isAlreadyBoss) {
                // ボス化の実行 (ランダムレベル)
                EntityPatchHandler.setupBoss(mob, (ServerLevel) mob.level());
                
                // アイテムを消費 (クリエイティブでない場合)
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                
                return InteractionResult.SUCCESS;
            } else {
                // すでにボスの場合は使用できない
                return InteractionResult.FAIL;
            }
        }
        
        return InteractionResult.PASS;
    }
}
