package org.plugin.hardmore.entities.goals.skills.ArrowRain;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class ArrowRainDelta {

    public static final Codec<ArrowRainDelta> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("velocity").forGetter(delta -> delta.velocity),
            Codec.DOUBLE.fieldOf("spread").forGetter(delta -> delta.spread),
            Codec.INT.fieldOf("shotCount").forGetter(delta -> delta.shotCount)
    ).apply(instance, ArrowRainDelta::new));

    public float velocity;
    public double spread = 0.3D;
    public int shotCount;

    public ArrowRainDelta(float velocity, double spread, int sohtCount) {
        this.velocity = velocity;
        this.shotCount = sohtCount;
        this.spread = spread;
    }
}
