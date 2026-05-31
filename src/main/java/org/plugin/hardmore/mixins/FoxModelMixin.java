package org.plugin.hardmore.mixins;

import net.minecraft.client.model.FoxModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Fox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoxModel.class)
public abstract class FoxModelMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart body;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/Fox;FFFFF)V", at = @At("TAIL"))
    private void addCustomAnimations(Fox entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        try {
            ModelPart leftEar = this.head.getChild("left_ear");
            ModelPart rightEar = this.head.getChild("right_ear");
            ModelPart tail = this.body.getChild("tail");

            // 歩行中でない時にアニメーションを適用
            if (limbSwingAmount < 0.1F) {
                float time = ageInTicks + entity.getId() * 123.45F;
                
                // --- 1. 耳のピクピク (5秒周期) ---
                float earCycle = time % 100;
                float rightEarCycle = (time + 40) % 100;

                leftEar.zRot = (earCycle < 6) ? Mth.sin(earCycle * Mth.PI / 2.0F) * 0.05F : 0;
                rightEar.zRot = (rightEarCycle < 6) ? -(Mth.sin(rightEarCycle * Mth.PI / 2.0F) * 0.05F) : 0;

                // --- 2. 尻尾の揺れ ---
                boolean isTamed = entity.getPersistentData().getBoolean("hardmore:is_tamed");
                float wagSpeed = (isTamed && !entity.isSleeping() && !entity.isSitting()) ? 0.15F : 0.05F;
                float swing = Mth.sin(time * wagSpeed);
                
                if (entity.getPersistentData().getBoolean("hardmore:is_chasing_tail")) {
                    tail.yRot = 1.2F + swing * 0.2F; 
                    tail.xRot = 0.2F;
                    tail.zRot = swing * 0.1F;
                } else if (entity.isSleeping()) {
                    tail.yRot = swing * 0.015f;
                    tail.zRot = swing * 0.03F;
                } else if (entity.isSitting()) {
                    tail.yRot = swing * 0.1F;
                } else {
                    tail.zRot = swing * 0.05F; 
                    tail.xRot = swing * 0.02F;
                    tail.yRot = 0;
                }
            }
        } catch (Exception e) {
            // Ignore if parts not found
        }
    }
}
