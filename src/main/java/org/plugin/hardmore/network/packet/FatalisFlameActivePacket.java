package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record FatalisFlameActivePacket(boolean active, int duration, int variant) implements CustomPacketPayload {
    public static final Type<FatalisFlameActivePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "fatalis_flame_active"));

    public static final StreamCodec<FriendlyByteBuf, FatalisFlameActivePacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBoolean(packet.active());
                buf.writeInt(packet.duration());
                buf.writeInt(packet.variant());
            },
            buf -> new FatalisFlameActivePacket(
                    buf.readBoolean(),
                    buf.readInt(),
                    buf.readInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
