package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

import java.util.ArrayList;
import java.util.List;

public record DetailedEntityStatusPacket(
        int entityId,
        String name,
        String mobType,
        String hostility,
        float hpRatio,
        float attack,
        float detectionRange,
        int minCooldown,
        int maxCooldown,
        boolean isBoss,
        double score,
        List<String> skills
) implements CustomPacketPayload {
    public static final Type<DetailedEntityStatusPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "detailed_entity_status"));

    public static final StreamCodec<FriendlyByteBuf, DetailedEntityStatusPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.entityId);
                buf.writeUtf(packet.name);
                buf.writeUtf(packet.mobType);
                buf.writeUtf(packet.hostility);
                buf.writeFloat(packet.hpRatio);
                buf.writeFloat(packet.attack);
                buf.writeFloat(packet.detectionRange);
                buf.writeVarInt(packet.minCooldown);
                buf.writeVarInt(packet.maxCooldown);
                buf.writeBoolean(packet.isBoss);
                buf.writeDouble(packet.score);
                buf.writeCollection(packet.skills, FriendlyByteBuf::writeUtf);
            },
            buf -> new DetailedEntityStatusPacket(
                    buf.readVarInt(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readDouble(),
                    buf.readCollection(ArrayList::new, FriendlyByteBuf::readUtf)
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
