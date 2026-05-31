package org.plugin.hardmore.utility.record;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record ParticleRecord(Vec3 location, Vec3 velocity, int count) {
}
