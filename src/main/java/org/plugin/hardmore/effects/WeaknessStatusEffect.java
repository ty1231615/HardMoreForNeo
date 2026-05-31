package org.plugin.hardmore.effects;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class WeaknessStatusEffect extends MobEffect {
    public WeaknessStatusEffect() {
        super(MobEffectCategory.HARMFUL, 0x4B4B4B); // 灰色
    }
}
