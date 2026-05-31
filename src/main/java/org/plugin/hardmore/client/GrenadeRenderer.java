package org.plugin.hardmore.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ShulkerBulletRenderer;
import net.minecraft.world.entity.projectile.ShulkerBullet;

public class GrenadeRenderer extends ShulkerBulletRenderer {
    public GrenadeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
