package org.plugin.hardmore.entities.custom.wither;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.plugin.hardmore.Hardmore;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AstralWitherEntityRenderer extends GeoEntityRenderer<AstralWItherEntity> {
    public AstralWitherEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.tryParse(Hardmore.MODID + ":wither")));
    }

    @Override
    public void actuallyRender(PoseStack poseStack, AstralWItherEntity animatable, BakedGeoModel model, @Nullable RenderType renderType, MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int renderColor) {
        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, renderColor);

        GeoBone centerHead = model.getBone("center_head").get();
        centerHead.setRotY(animatable.getYHeadRot());
        centerHead.setRotX(animatable.getXRot());
    }
}
