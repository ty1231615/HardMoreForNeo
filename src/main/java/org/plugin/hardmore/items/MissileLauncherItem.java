package org.plugin.hardmore.items;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MissileLauncherItem extends Item {

    public MissileLauncherItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (level.isClientSide) return;
        int usedTicks = this.getUseDuration(stack, livingEntity) - remainingUseDuration;
        
        // 10tick（0.5秒）ごとに層（発射数）がたまる演出
        if (usedTicks % 10 == 0 && usedTicks > 0) {
            int layers = usedTicks / 10;
            if (layers <= 20) { // 最大20層くらいで音の上限
                level.playSound(null, livingEntity.getX(), livingEntity.getY(), livingEntity.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 0.5f + (layers * 0.05f));
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeLeft) {
        if (level.isClientSide || !(livingEntity instanceof Player player)) return;
        
        int usedTicks = this.getUseDuration(stack, livingEntity) - timeLeft;
        int layers = Math.max(1, usedTicks / 10); // 0.5秒で1発追加、最低1発
        
        // 視線の先のターゲットを探す
        Entity target = findTarget(player, level);

        CompoundTag data = player.getPersistentData();
        data.putInt("hardmore_missile_burst_count", layers);
        data.putInt("hardmore_missile_burst_delay", 0);
        if (target != null) {
            data.putInt("hardmore_missile_burst_target", target.getId());
        } else {
            data.remove("hardmore_missile_burst_target");
        }
    }

    private Entity findTarget(Player player, Level level) {
        double range = 100.0;
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eyePos.add(look.scale(range));
        
        AABB aabb = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0);
        Entity nearestTarget = null;
        double minDistance = Double.MAX_VALUE;

        for (Entity entity : level.getEntities(player, aabb, e -> e instanceof LivingEntity && e.isAlive())) {
            AABB targetAabb = entity.getBoundingBox().inflate(1.0); // 少し判定を大きくする
            java.util.Optional<Vec3> hit = targetAabb.clip(eyePos, end);
            if (hit.isPresent()) {
                double dist = eyePos.distanceToSqr(hit.get());
                if (dist < minDistance) {
                    minDistance = dist;
                    nearestTarget = entity;
                }
            }
        }
        return nearestTarget;
    }
}
