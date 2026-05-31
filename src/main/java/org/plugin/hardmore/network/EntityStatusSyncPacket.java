package org.plugin.hardmore.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record EntityStatusSyncPacket(int entityId, float toughness, float maxToughness, float laceration, float weakness, int lacerationLevel, int weaknessLevel, int lacerationDuration, int weaknessDuration) implements CustomPacketPayload {
    public static final Type<EntityStatusSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "entity_status_sync"));
    
    public static final StreamCodec<FriendlyByteBuf, EntityStatusSyncPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.entityId);
                buf.writeFloat(packet.toughness);
                buf.writeFloat(packet.maxToughness);
                buf.writeFloat(packet.laceration);
                buf.writeFloat(packet.weakness);
                buf.writeVarInt(packet.lacerationLevel);
                buf.writeVarInt(packet.weaknessLevel);
                buf.writeVarInt(packet.lacerationDuration);
                buf.writeVarInt(packet.weaknessDuration);
            },
            buf -> new EntityStatusSyncPacket(
                buf.readVarInt(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
