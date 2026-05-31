package org.plugin.hardmore.entities.goals.otherDelta;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class MobEffectDelta {

    public static final Codec<MobEffectDelta> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("duration").forGetter(delta -> delta.duration),
            Codec.INT.fieldOf("amplifier").forGetter(delta -> delta.amplifier)
    ).apply(instance, MobEffectDelta::new));

    public int duration;
    public int amplifier;

    public MobEffectDelta(int duration, int amplifier) {
        this.duration = duration;
        this.amplifier = amplifier;
    }

}
