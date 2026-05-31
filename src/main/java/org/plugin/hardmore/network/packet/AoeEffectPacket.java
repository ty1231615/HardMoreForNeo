package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record AoeEffectPacket(double x, double y, double z, double x2, double y2, double z2, int aoeType, float size, float size2, int duration, int color) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AoeEffectPacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "aoe_effect"));

    public static final StreamCodec<FriendlyByteBuf, AoeEffectPacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeDouble(packet.x);
                buf.writeDouble(packet.y);
                buf.writeDouble(packet.z);
                buf.writeDouble(packet.x2);
                buf.writeDouble(packet.y2);
                buf.writeDouble(packet.z2);
                buf.writeVarInt(packet.aoeType);
                buf.writeFloat(packet.size);
                buf.writeFloat(packet.size2);
                buf.writeVarInt(packet.duration);
                buf.writeInt(packet.color);
            },
            buf -> new AoeEffectPacket(
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readVarInt(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readInt()
            )
    );

    @Override
    public CustomPacketPayload.Type<AoeEffectPacket> type() {
        return TYPE;
    }
}
