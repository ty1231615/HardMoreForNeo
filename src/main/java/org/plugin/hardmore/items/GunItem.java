package org.plugin.hardmore.items;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.plugin.hardmore.entities.projectiles.bullet.BulletProjectile;
import software.bernie.geckolib.animation.RawAnimation;

public interface GunItem<Bullet extends BulletProjectile> extends ItemLike {

    int GetReloadTime();
    RawAnimation GetReloadAnimation();
    RawAnimation GetFireAnimation();

    Bullet Fire(ItemStack stack, Level level, LivingEntity entity, int timeLeft);
    void Reload(ItemStack stack, ServerLevel level, LivingEntity entity);
}
