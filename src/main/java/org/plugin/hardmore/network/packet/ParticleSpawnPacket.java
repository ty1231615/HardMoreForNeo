package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

// 遠距離強制表示用パーティクルパケット
public record ParticleSpawnPacket(double x, double y, double z, double vx, double vy, double vz, int count, float spread) implements CustomPacketPayload {
    public static final Type<ParticleSpawnPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "particle_spawn"));

    // 8つの引数を持つため、compositeを入れ子にするか、手動で実装する必要があります
    public static final StreamCodec<FriendlyByteBuf, ParticleSpawnPacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeDouble(packet.x());
                buf.writeDouble(packet.y());
                buf.writeDouble(packet.z());
                buf.writeDouble(packet.vx());
                buf.writeDouble(packet.vy());
                buf.writeDouble(packet.vz());
                buf.writeInt(packet.count());
                buf.writeFloat(packet.spread());
            },
            buf -> new ParticleSpawnPacket(
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readInt(),
                    buf.readFloat()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
