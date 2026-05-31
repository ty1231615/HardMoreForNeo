package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record ScreenShakePacket(float intensity, int duration) implements CustomPacketPayload {
    public static final Type<ScreenShakePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "screen_shake"));

    public static final StreamCodec<FriendlyByteBuf, ScreenShakePacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ScreenShakePacket::intensity,
            ByteBufCodecs.INT, ScreenShakePacket::duration,
            ScreenShakePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
