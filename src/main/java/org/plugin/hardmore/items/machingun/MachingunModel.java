package org.plugin.hardmore.items.machingun;

import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;
import software.bernie.geckolib.model.GeoModel;

public class MachingunModel extends GeoModel<MachingunItem> {
    @Override
    public ResourceLocation getModelResource(MachingunItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "geo/item/machingun.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MachingunItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "textures/item/machingun.png");
    }

    @Override
    public ResourceLocation getAnimationResource(MachingunItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "animations/item/machingun.animation.json");
    }
}
