package org.plugin.hardmore.mixins;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import org.plugin.hardmore.entities.projectiles.HardShulkerBullet;
import org.plugin.hardmore.utility.mixin.IShulkerBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShulkerBullet.class)
public abstract class ShulkerBulletMixin implements IShulkerBullet {
    @Shadow(aliases = {"target", "finalTarget", "f_37332_"})
    private Entity target;

    @Override
    public Entity hardmore$getTarget() {
        return this.target;
    }

}
