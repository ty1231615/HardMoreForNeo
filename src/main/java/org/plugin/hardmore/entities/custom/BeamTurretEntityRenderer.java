package org.plugin.hardmore.entities.custom;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BeamTurretEntityRenderer extends EntityRenderer<BeamTurretEntity> {
    public static final ResourceLocation BEAM_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");
    private final EndCrystalRenderer crystalRenderer;
    private EndCrystal dummyCrystal;

    public BeamTurretEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.crystalRenderer = new EndCrystalRenderer(context);
    }

    @Override
    public boolean shouldRender(BeamTurretEntity entity, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(entity, frustum, x, y, z)) {
            return true;
        }
        // Beams are 100 blocks long, so we inflate the check area significantly
        return frustum.isVisible(new AABB(entity.position(), entity.position()).inflate(100.0D));
    }

    @Override
    public void render(BeamTurretEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // 1. Render End Crystal
        if (this.dummyCrystal == null || this.dummyCrystal.level() != entity.level()) {
            this.dummyCrystal = new EndCrystal(entity.level(), entity.getX(), entity.getY(), entity.getZ());
            this.dummyCrystal.setShowBottom(false);
        }
        
        poseStack.pushPose();
        this.dummyCrystal.tickCount = entity.tickCount;
        this.dummyCrystal.setPos(entity.getX(), entity.getY(), entity.getZ());
        crystalRenderer.render(this.dummyCrystal, yaw, partialTicks, poseStack, buffer, packedLight);
        poseStack.popPose();

        // 2. Render Beams
        float rotationSpeed = entity.getRotationSpeed();
        float currentYaw = ((entity.tickCount + partialTicks) * rotationSpeed) % 360;
        int type = entity.getBeamType();
        float r = 1.0f, g = 1.0f, b = 1.0f;
        switch (type) {
            case 0 -> { r = 1.0f; g = 0.2f; b = 0.2f; }
            case 1 -> { r = 0.2f; g = 1.0f; b = 0.2f; }
            case 2 -> { r = 0.1f; g = 0.1f; b = 0.1f; }
        }

        for (int i = 0; i < 4; i++) {
            float angle = currentYaw + (i * 90);
            double rad = Math.toRadians(angle);
            Vec3 dir = new Vec3(Math.cos(rad), 0, Math.sin(rad));
            float distance = 100.0f;

            poseStack.pushPose();
            poseStack.translate(0, 0.5, 0); // Origin at crystal center
            
            float beamYaw = (float) (Math.atan2(dir.x, dir.z) * (180.0 / Math.PI));
            poseStack.mulPose(Axis.YP.rotationDegrees(beamYaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));

            float gameTime = (float) entity.level().getGameTime() + partialTicks;
            poseStack.mulPose(Axis.YP.rotationDegrees(gameTime * 50.0F));

            float f = Mth.frac(-gameTime * 0.2F);
            float f1 = -1.0F + f;
            float f2 = distance * 2.0F + f1;
            float radius = 0.3f;

            PoseStack.Pose pose = poseStack.last();
            VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.beaconBeam(BEAM_LOCATION, true));

            // Core
            renderPart(pose, vertexConsumer, 1.0F, 1.0F, 1.0F, 0.9F, 0.0F, distance, 0.0F, 1.0F, f1, f2, radius * 0.5f);
            // Main Beam
            renderPart(pose, vertexConsumer, r, g, b, 0.8F, 0.0F, distance, 0.0F, 1.0F, f1, f2, radius);
            // Glow
            renderPart(pose, vertexConsumer, r, g, b, 0.2F, 0.0F, distance, 0.0F, 1.0F, f1, f2, radius * 3.0f);

            poseStack.popPose();
        }

        super.render(entity, yaw, partialTicks, poseStack, buffer, packedLight);
    }

    private static void renderPart(PoseStack.Pose pose, VertexConsumer consumer, float r, float g, float b, float a, float minY, float maxY, float minU, float maxU, float minV, float maxV, float size) {
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, -size, size, -size, -size, minU, maxU, minV, maxV);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, size, -size, -size, -size, minU, maxU, minV, maxV);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, -size, -size, size, -size, minU, maxU, minV, maxV);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, size, size, size, -size, minU, maxU, minV, maxV);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, -size, size, -size, size, minU, maxU, minV, maxV);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, size, -size, -size, size, minU, maxU, minV, maxV);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, -size, -size, size, size, minU, maxU, minV, maxV);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, size, size, size, size, minU, maxU, minV, maxV);
    }

    private static void renderQuad(PoseStack.Pose pose, VertexConsumer consumer, float r, float g, float b, float a, float minY, float maxY, float minX, float maxX, float minZ, float maxZ, float minU, float maxU, float minV, float maxV) {
        addVertex(pose, consumer, r, g, b, a, maxY, minX, minZ, maxU, minV);
        addVertex(pose, consumer, r, g, b, a, minY, minX, minZ, maxU, maxV);
        addVertex(pose, consumer, r, g, b, a, minY, maxX, maxZ, minU, maxV);
        addVertex(pose, consumer, r, g, b, a, maxY, maxX, maxZ, minU, maxV);
    }

    private static void addVertex(PoseStack.Pose pose, VertexConsumer consumer, float r, float g, float b, float a, float y, float x, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(0)
                .setLight(15728880)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(BeamTurretEntity entity) {
        return ResourceLocation.withDefaultNamespace("textures/entity/end_crystal/end_crystal.png");
    }
}
