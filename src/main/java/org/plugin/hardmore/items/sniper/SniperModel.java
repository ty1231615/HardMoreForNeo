package org.plugin.hardmore.items.sniper;

import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;
import software.bernie.geckolib.model.GeoModel;

public class SniperModel extends GeoModel<SniperItem> {
    @Override
    public ResourceLocation getModelResource(SniperItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "geo/item/sniper.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(SniperItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "textures/item/sniper.png");
    }

    @Override
    public ResourceLocation getAnimationResource(SniperItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "animations/item/sniper.animation.json");
    }
}
