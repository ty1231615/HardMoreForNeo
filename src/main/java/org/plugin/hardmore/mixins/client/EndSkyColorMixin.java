package org.plugin.hardmore.mixins.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.HardmoreSound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DimensionSpecialEffects.EndEffects.class)
public class EndSkyColorMixin {
    @Inject(method = "getBrightnessDependentFogColor", at = @At("RETURN"), cancellable = true)
    private void hardmore$changeSkyColor(Vec3 p_108852_, float p_108853_, CallbackInfoReturnable<Vec3> cir) {
        if (HardmoreSound.ClientSoundHandler.isFatalisFlameActive()) {
            int type = HardmoreSound.ClientSoundHandler.getFatalisFlameType();
            if (type == 0) { // DragonFatalisFlame (Red/Orange)
                cir.setReturnValue(new Vec3(0.4, 0.1, 0.0));
            } else if (type == 1) { // DragonCycloneBreath (Purple/Dark)
                cir.setReturnValue(new Vec3(0.2, 0.0, 0.3));
            }
        }
    }
}
