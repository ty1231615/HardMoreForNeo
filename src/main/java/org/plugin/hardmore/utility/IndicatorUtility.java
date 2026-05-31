package org.plugin.hardmore.utility;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.network.packet.AoeEffectPacket;

public class IndicatorUtility {

    /**
     * 円形のインジケーターを表示します。
     */
    public static void drawCircleIndicator(ServerLevel level, Vec3 center, double radius) {
        PacketDistributor.sendToAllPlayers(new AoeEffectPacket(center.x, center.y, center.z, 0, 0, 0, 1, (float)radius, 0.0f, 10, 0x77FF0000));
    }

    /**
     * 塗りつぶされた（密度の高い）円形インジケーターを表示します。
     */
    public static void drawFilledCircleIndicator(ServerLevel level, Vec3 center, double radius) {
        drawCircleIndicator(level, center, radius);
    }

    /**
     * 直線のインジケーターを表示します。
     */
    public static void drawLineIndicator(ServerLevel level, Vec3 start, Vec3 end) {
        PacketDistributor.sendToAllPlayers(new AoeEffectPacket(start.x, start.y, start.z, end.x, end.y, end.z, 0, 1.0f, 0.0f, 10, 0x77FF0000));
    }

    /**
     * 扇形（コーン状）のインジケーターを表示します。
     */
    public static void drawSectorIndicator(ServerLevel level, Vec3 center, Vec3 direction, double radius, double angleDegrees) {
        PacketDistributor.sendToAllPlayers(new AoeEffectPacket(center.x, center.y, center.z, direction.x, direction.y, direction.z, 2, (float)radius, (float)angleDegrees, 10, 0x77FF0000));
    }
}
