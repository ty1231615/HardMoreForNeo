package org.plugin.hardmore.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public record ComboSyncPacket(int comboCount, float comboBonus) implements CustomPacketPayload {
    public static final Type<ComboSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "combo_sync"));

    public static final StreamCodec<FriendlyByteBuf, ComboSyncPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ComboSyncPacket::comboCount,
            ByteBufCodecs.FLOAT, ComboSyncPacket::comboBonus,
            ComboSyncPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
