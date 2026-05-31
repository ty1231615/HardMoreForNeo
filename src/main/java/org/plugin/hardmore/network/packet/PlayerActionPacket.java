package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record PlayerActionPacket(int actionId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerActionPacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "player_action"));

    public static final StreamCodec<FriendlyByteBuf, PlayerActionPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            PlayerActionPacket::actionId,
            PlayerActionPacket::new
    );

    @Override
    public CustomPacketPayload.Type<PlayerActionPacket> type() {
        return TYPE;
    }
}
