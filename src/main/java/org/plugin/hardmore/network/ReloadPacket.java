package org.plugin.hardmore.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

/**
 * クライアントからサーバーへ銃のリロードを要求するためのパケット。
 * マルチプレイヤー環境で正しくリロード処理を行うために使用されます。
 */
public record ReloadPacket() implements CustomPacketPayload {
    public static final Type<ReloadPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "reload"));
    public static final StreamCodec<FriendlyByteBuf, ReloadPacket> STREAM_CODEC = StreamCodec.unit(new ReloadPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
