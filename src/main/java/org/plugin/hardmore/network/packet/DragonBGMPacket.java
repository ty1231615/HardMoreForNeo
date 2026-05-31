package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

import java.util.UUID;

public record DragonBGMPacket(UUID dragonUUID, int entityId, int bgmTrack, boolean active) implements CustomPacketPayload {
    public static final Type<DragonBGMPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "dragon_bgm"));

    public static final StreamCodec<FriendlyByteBuf, DragonBGMPacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUUID(packet.dragonUUID());
                buf.writeInt(packet.entityId());
                buf.writeInt(packet.bgmTrack());
                buf.writeBoolean(packet.active());
            },
            buf -> new DragonBGMPacket(
                    buf.readUUID(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readBoolean()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
