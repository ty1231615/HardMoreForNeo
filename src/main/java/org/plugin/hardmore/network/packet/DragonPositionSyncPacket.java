package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record DragonPositionSyncPacket(int entityId, double x, double y, double z, float yRot, float xRot) implements CustomPacketPayload {
    public static final Type<DragonPositionSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "dragon_position_sync"));

    public static final StreamCodec<FriendlyByteBuf, DragonPositionSyncPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DragonPositionSyncPacket::entityId,
            ByteBufCodecs.DOUBLE, DragonPositionSyncPacket::x,
            ByteBufCodecs.DOUBLE, DragonPositionSyncPacket::y,
            ByteBufCodecs.DOUBLE, DragonPositionSyncPacket::z,
            ByteBufCodecs.FLOAT, DragonPositionSyncPacket::yRot,
            ByteBufCodecs.FLOAT, DragonPositionSyncPacket::xRot,
            DragonPositionSyncPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
