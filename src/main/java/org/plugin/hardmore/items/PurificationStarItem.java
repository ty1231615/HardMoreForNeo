package org.plugin.hardmore.items;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.plugin.hardmore.EntityPatchHandler;

public class PurificationStarItem extends Item {
    public PurificationStarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Mob mob && !player.level().isClientSide) {
            boolean isBoss = mob.getTags().contains("hardmore_strengthened");
            
            if (isBoss) {
                // 友好または中立モブかチェック
                boolean isFriendlyOrNeutral = target instanceof Animal || 
                                              target instanceof TamableAnimal || 
                                              target instanceof NeutralMob || 
                                              target.getTags().contains("hardmore_shulker_friend");

                if (isFriendlyOrNeutral) {
                    EntityPatchHandler.resetBoss(mob);
                    
                    if (player.level() instanceof ServerLevel world) {
                        world.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
                        world.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 1.0F, 2.0F);
                    }
                    
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    
                    player.displayClientMessage(Component.literal("§aモブのボス化を解除しました。"), true);
                    return InteractionResult.SUCCESS;
                } else {
                    player.displayClientMessage(Component.literal("§cこのアイテムは友好・中立モブにのみ使用できます。"), true);
                }
            } else {
                player.displayClientMessage(Component.literal("§cこのモブはボス化していません。"), true);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true; // エンチャントの靄
    }
}
