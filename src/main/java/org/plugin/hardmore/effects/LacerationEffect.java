package org.plugin.hardmore.effects;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class LacerationEffect extends MobEffect {
    public LacerationEffect() {
        super(MobEffectCategory.HARMFUL, 0x8B0000); // 暗い赤色
    }
}
