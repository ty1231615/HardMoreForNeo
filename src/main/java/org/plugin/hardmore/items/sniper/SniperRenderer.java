package org.plugin.hardmore.items.sniper;


import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class SniperRenderer extends GeoItemRenderer<SniperItem> {
    public SniperRenderer() {
        super(new DefaultedItemGeoModel<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "sniper")));
    }
}
