package org.plugin.hardmore.mixins.client;

import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
    /**
     * 1.21.1 準拠のシグネチャに修正: (Camera, FogMode, float, boolean, float)
     */
    @Inject(method = "setupFog", at = @At("HEAD"), cancellable = true)
    private static void hardmore$removeDragonFog(Camera camera, FogRenderer.FogMode fogMode, float farPlaneDistance, boolean farPlaneIsDistance, float partialTick, CallbackInfo ci) {
        if (camera.getEntity() == null || camera.getEntity().level() == null) return;
        
        // エンド次元かつ周囲にドラゴンがいる場合のみ、フォグの設定をキャンセルする
        if (camera.getEntity().level().dimension() == net.minecraft.world.level.Level.END) {
            List<EnderDragon> dragons = camera.getEntity().level().getEntitiesOfClass(EnderDragon.class, camera.getEntity().getBoundingBox().inflate(512.0));
            if (!dragons.isEmpty()) {
                ci.cancel();
            }
        }
    }
}
