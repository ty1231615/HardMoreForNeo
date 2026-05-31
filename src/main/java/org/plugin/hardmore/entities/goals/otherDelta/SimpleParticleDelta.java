package org.plugin.hardmore.entities.goals.otherDelta;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public class SimpleParticleDelta {

    public int count;
    public Vec3 offset;
    public double speed;

    public static Vec3 ZeroSet = new Vec3(0, 0, 0);

    public SimpleParticleDelta( int count, double speed, Vec3 offset) {
        this.count = count;
        this.speed = speed;
        this.offset = offset;
    }

    public void spawn(ServerLevel world, SimpleParticleType particle, Vec3 pos) {
        world.sendParticles(
                particle,
                pos.x, pos.y, pos.z,
                count,
                offset.x, offset.y, offset.z, speed
        );
    }

}
