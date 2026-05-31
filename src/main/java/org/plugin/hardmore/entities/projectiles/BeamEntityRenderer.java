package org.plugin.hardmore.entities.projectiles;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class BeamEntityRenderer extends EntityRenderer<BeamEntity> {
    public static final ResourceLocation BEAM_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");

    public BeamEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(BeamEntity entity, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(entity, frustum, x, y, z)) {
            return true;
        }
        Vec3 start = entity.position();
        Vec3 end = entity.getTargetPos();
        return frustum.isVisible(new AABB(start, end).inflate(1.0D));
    }

    @Override
    public void render(BeamEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 start = entity.getPosition(partialTicks);
        Vec3 end = entity.getTargetPos();
        
        // ターゲットが未設定（初期値0,0,0）の場合は描画をスキップ
        if (end.lengthSqr() < 1.0) return;

        Vec3 diff = end.subtract(start);
        float distance = (float) diff.length();
        if (distance <= 0) return;

        poseStack.pushPose();
        
        float rotationYaw = (float) (Math.atan2(diff.x, diff.z) * (180.0 / Math.PI));
        float pitch = (float) (Math.atan2(-diff.y, Math.sqrt(diff.x * diff.x + diff.z * diff.z)) * (180.0 / Math.PI));

        poseStack.mulPose(Axis.YP.rotationDegrees(rotationYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch + 90.0F));

        float gameTime = (float) entity.level().getGameTime() + partialTicks;
        poseStack.mulPose(Axis.YP.rotationDegrees(gameTime * 50.0F)); // ビーム本体を回転させる

        float f = Mth.frac(-gameTime * 0.2F);
        float f1 = -1.0F + f;
        float f2 = distance * 2.0F + f1;

        float r = entity.getR();
        float g = entity.getG();
        float b = entity.getB();
        float radius = entity.getRadius();
        float glow = entity.getGlow();

        PoseStack.Pose pose = poseStack.last();
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.beaconBeam(BEAM_LOCATION, true));

        // 1. コア（中心の明るい部分）
        renderPart(pose, vertexConsumer, 1.0F, 1.0F, 1.0F, 0.9F, 0.0F, distance, 0.0F, 1.0F, f1, f2, radius * 0.5f);
        
        // 2. メインビーム（色付き）
        renderPart(pose, vertexConsumer, r, g, b, 0.8F, 0.0F, distance, 0.0F, 1.0F, f1, f2, radius);
        
        // 3. グロー演出（外側のぼんやりした光）
        if (glow > 0) {
            renderPart(pose, vertexConsumer, r, g, b, 0.3F * glow, 0.0F, distance, 0.0F, 1.0F, f1, f2, radius * 2.0f);
            renderPart(pose, vertexConsumer, r, g, b, 0.1F * glow, 0.0F, distance, 0.0F, 1.0F, f1, f2, radius * 4.0f);
        }

        poseStack.popPose();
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
    public ResourceLocation getTextureLocation(BeamEntity entity) {
        return BEAM_LOCATION;
    }
}
