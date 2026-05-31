package org.plugin.hardmore.entities.projectiles.bullet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.Hardmore;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BulletProjectileRenderer extends GeoEntityRenderer<BulletProjectile> {
    public static final ResourceLocation TRAIL_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");

    public BulletProjectileRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "bullet")));
    }

    @Override
    public boolean shouldRender(BulletProjectile entity, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(entity, frustum, x, y, z)) {
            return true;
        }
        // 発射地点と着弾地点を結ぶ範囲が視界に入っていれば描画する
        Vec3 start = entity.getStartPos();
        Vec3 end = entity.getTargetPos();
        if (start.lengthSqr() > 0 && end.lengthSqr() > 0) {
            return frustum.isVisible(new AABB(start, end).inflate(1.0D));
        }
        return false;
    }

    @Override
    public void render(BulletProjectile entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 start = entity.getStartPos();
        Vec3 end = entity.getTargetPos();
        
        // 座標が未同期（0,0,0）の場合は描画しない
        if (start.lengthSqr() < 0.0001 || end.lengthSqr() < 0.0001) return;

        // 1. 弾丸モデルの描画 (1ティック以内で消えるように)
        if (entity.tickCount < 1) {
            Vec3 actualPos = entity.getPosition(partialTicks);
            poseStack.pushPose();
            // 弾丸モデルを非常に高速に移動させる（見た目上の弾丸）
            Vec3 visualPos = start.lerp(end, partialTicks);
            poseStack.translate(visualPos.x - actualPos.x, visualPos.y - actualPos.y, visualPos.z - actualPos.z);
            super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
            poseStack.popPose();
        }

        // 2. 軌跡（トレーサー）の描画
        renderTracerLine(entity, start, end, partialTicks, poseStack, buffer);
    }

    private void renderTracerLine(BulletProjectile entity, Vec3 start, Vec3 end, float partialTicks, PoseStack poseStack, MultiBufferSource buffer) {
        Vec3 diff = end.subtract(start);
        float trailLength = (float) diff.length();
        if (trailLength < 0.1f) return;

        poseStack.pushPose();
        
        Vec3 actualPos = entity.getPosition(partialTicks);
        poseStack.translate(start.x - actualPos.x, start.y - actualPos.y, start.z - actualPos.z);

        Vec3 renderDir = diff.normalize();
        float rotationYaw = (float) (Math.atan2(renderDir.x, renderDir.z) * (180.0 / Math.PI));
        float pitch = (float) (Math.atan2(-renderDir.y, Math.sqrt(renderDir.x * renderDir.x + renderDir.z * renderDir.z)) * (180.0 / Math.PI));

        poseStack.mulPose(Axis.YP.rotationDegrees(rotationYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch + 90.0F));

        VertexConsumer consumer = buffer.getBuffer(RenderType.beaconBeam(TRAIL_TEXTURE, true));
        PoseStack.Pose pose = poseStack.last();
        
        float size = 0.03f; // 大幅に細く設定
        
        // 透明度：MAX_TRACER_LIFE(10) に基づいて減衰
        float fade = 1.0f - ((entity.tickCount + partialTicks) / (float)BulletProjectile.MAX_TRACER_LIFE);
        float alpha = Math.max(0, fade); // 最初は不透明(1.0)から開始

        if (alpha > 0.01f) {
            renderPart(pose, consumer, 1.0F, 1.0F, 1.0F, alpha, 0.0F, trailLength, size);
            renderPart(pose, consumer, 1.0F, 1.0F, 1.0F, alpha * 0.5f, 0.0F, trailLength, size * 2.0f); // 外光も不透明度を調整
        }

        poseStack.popPose();
    }

    private void renderPart(PoseStack.Pose pose, VertexConsumer consumer, float r, float g, float b, float a, float minY, float maxY, float size) {
        // BeamEntityRendererに近いリッチな描画方式
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, -size, size, -size, -size, 0, 1, 0, 1);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, size, -size, -size, -size, 0, 1, 0, 1);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, -size, -size, size, -size, 0, 1, 0, 1);
        renderQuad(pose, consumer, r, g, b, a, minY, maxY, size, size, size, -size, 0, 1, 0, 1);
    }

    private void renderQuad(PoseStack.Pose pose, VertexConsumer consumer, float r, float g, float b, float a, float minY, float maxY, float minX, float maxX, float minZ, float maxZ, float minU, float maxU, float minV, float maxV) {
        addVertex(pose, consumer, r, g, b, a, maxY, minX, minZ, maxU, minV);
        addVertex(pose, consumer, r, g, b, a, minY, minX, minZ, maxU, maxV);
        addVertex(pose, consumer, r, g, b, a, minY, maxX, maxZ, minU, maxV);
        addVertex(pose, consumer, r, g, b, a, maxY, maxX, maxZ, minU, maxV);
    }

    private void addVertex(PoseStack.Pose pose, VertexConsumer consumer, float r, float g, float b, float a, float y, float x, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(0)
                .setLight(15728880) 
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
