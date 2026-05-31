package org.plugin.hardmore.utility.record;

import net.minecraft.core.particles.ParticleOptions;

public record ParticleSettings(ParticleOptions type, int count, double dx, double dy, double dz, double speed) {
}
