package org.plugin.hardmore.entities.projectiles.crystal;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;

public class CrystalProjectileRenderer extends EntityRenderer<CrystalProjectile> {
    private final EndCrystalRenderer internalRenderer;
    private static EndCrystal dummyCrystal = null;
    private static final ResourceLocation CRYSTAL_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/end_crystal/end_crystal.png");

    public CrystalProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.internalRenderer = new EndCrystalRenderer(context);
    }

    @Override
    public void render(CrystalProjectile entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (dummyCrystal == null) {
            dummyCrystal = new EndCrystal(EntityType.END_CRYSTAL, entity.level());
            dummyCrystal.setShowBottom(false);
        }
        
        poseStack.pushPose();
        // 必要に応じてスケールや回転を調整
        poseStack.scale(0.8F, 0.8F, 0.8F);
        this.internalRenderer.render(dummyCrystal, entityYaw, partialTicks, poseStack, buffer, packedLight);
        poseStack.popPose();
        
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(CrystalProjectile entity) {
        return CRYSTAL_LOCATION;
    }
}
