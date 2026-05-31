package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

/**
 * 改良版：レイヤード・パーティクル同期パケット。
 * 密度指定（density）と威力（intensity）を追加。
 */
public record FatalisParticlePacket(double x, double y, double z, double vx, double vy, double vz, int layerType, boolean isSoul, float density, float intensity) implements CustomPacketPayload {
    public static final Type<FatalisParticlePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "fatalis_particle"));

    public static final StreamCodec<FriendlyByteBuf, FatalisParticlePacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeDouble(packet.x());
                buf.writeDouble(packet.y());
                buf.writeDouble(packet.z());
                buf.writeDouble(packet.vx());
                buf.writeDouble(packet.vy());
                buf.writeDouble(packet.vz());
                buf.writeInt(packet.layerType());
                buf.writeBoolean(packet.isSoul());
                buf.writeFloat(packet.density());
                buf.writeFloat(packet.intensity());
            },
            buf -> new FatalisParticlePacket(
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readInt(),
                    buf.readBoolean(),
                    buf.readFloat(),
                    buf.readFloat()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
