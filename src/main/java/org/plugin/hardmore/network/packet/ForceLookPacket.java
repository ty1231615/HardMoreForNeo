package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record ForceLookPacket(float yaw, float pitch) implements CustomPacketPayload {
    public static final Type<ForceLookPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "force_look"));

    public static final StreamCodec<FriendlyByteBuf, ForceLookPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ForceLookPacket::yaw,
            ByteBufCodecs.FLOAT, ForceLookPacket::pitch,
            ForceLookPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
