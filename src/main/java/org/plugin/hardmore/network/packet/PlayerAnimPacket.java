package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record PlayerAnimPacket(int entityId, String animName) implements CustomPacketPayload {
    public static final Type<PlayerAnimPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "player_anim"));

    public static final StreamCodec<FriendlyByteBuf, PlayerAnimPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlayerAnimPacket::entityId,
            ByteBufCodecs.STRING_UTF8, PlayerAnimPacket::animName,
            PlayerAnimPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
