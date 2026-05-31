package org.plugin.hardmore.items.machingun;

import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.items.ModItems;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class MachingunRenderer extends GeoItemRenderer<MachingunItem> {
    public MachingunRenderer() {
        super(new MachingunModel());
    }
}
