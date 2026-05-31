package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record SlashEffectPacket(double x, double y, double z, float yaw, float pitch, int effectType) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SlashEffectPacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "slash_effect"));

    public static final StreamCodec<FriendlyByteBuf, SlashEffectPacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeDouble(packet.x);
                buf.writeDouble(packet.y);
                buf.writeDouble(packet.z);
                buf.writeFloat(packet.yaw);
                buf.writeFloat(packet.pitch);
                buf.writeVarInt(packet.effectType);
            },
            buf -> new SlashEffectPacket(
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt()
            )
    );

    @Override
    public CustomPacketPayload.Type<SlashEffectPacket> type() {
        return TYPE;
    }
}
