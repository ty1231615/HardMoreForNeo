package org.plugin.hardmore.network;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.plugin.hardmore.HardmoreSound;
import org.plugin.hardmore.client.ClientVisualEffectHandler;
import org.plugin.hardmore.network.packet.*;

/**
 * クライアント側のみで実行されるパケット処理をまとめたクラス。
 * 専用サーバー環境でのNoClassDefFoundErrorを防ぐために、クライアント専用クラス（Minecraft等）への参照をここに隔離します。
 */
@OnlyIn(Dist.CLIENT)
public class ClientPacketHandler {

    public static void handleEntityStatusSync(EntityStatusSyncPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity entity = mc.level.getEntity(payload.entityId());
                if (entity instanceof Monster monster) {
                    net.minecraft.nbt.CompoundTag data = monster.getPersistentData();
                    data.putFloat("hardmore_toughness_accumulation", payload.toughness());
                    data.putFloat("hardmore_toughness_max", payload.maxToughness());
                    data.putFloat("hardmore_laceration_accumulation", payload.laceration());
                    data.putFloat("hardmore_weakness_accumulation", payload.weakness());
                    data.putInt("hardmore_laceration_level", payload.lacerationLevel());
                    data.putInt("hardmore_weakness_level", payload.weaknessLevel());
                    data.putInt("hardmore_laceration_duration", payload.lacerationDuration());
                    data.putInt("hardmore_weakness_duration", payload.weaknessDuration());
                }
                org.plugin.hardmore.client.ClientStatusOverlay.updateStatus(payload.entityId(), payload.toughness(), payload.maxToughness(), payload.laceration(), payload.weakness(), payload.lacerationLevel(), payload.weaknessLevel(), payload.lacerationDuration(), payload.weaknessDuration());
            }
        });
    }

    public static void handleDetailedEntityStatus(DetailedEntityStatusPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            org.plugin.hardmore.client.ClientStatusOverlay.updateDetailedStatus(payload);
        });
    }

    public static void handleDragonBGM(DragonBGMPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            HardmoreSound.ClientSoundHandler.playDragonBGM(payload.bgmTrack(), payload.active());
        });
    }

    public static void handleFatalisFlameActive(FatalisFlameActivePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            HardmoreSound.ClientSoundHandler.setFatalisFlameActive(payload.active(), payload.duration(), payload.variant());
        });
    }

    public static void handleScreenShake(ScreenShakePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Hardmoreクラスのインスタンスメンバにアクセスする必要があるため、ClientModEvents等で管理するのが望ましいが、
            // 現状はHardmoreクラス自体がMinecraft.getInstance()等を使用しているため、そこへ転送します。
            org.plugin.hardmore.client.ClientModEvents.handleScreenShake(payload.intensity(), payload.duration());
        });
    }

    public static void handleDragonPositionSync(DragonPositionSyncPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity entity = mc.level.getEntity(payload.entityId());
                if (entity != null) {
                    entity.setPos(payload.x(), payload.y(), payload.z());
                    entity.setXRot(payload.xRot());
                    entity.setYRot(payload.yRot());
                    entity.setYHeadRot(payload.yRot());
                    entity.xOld = payload.x();
                    entity.yOld = payload.y();
                    entity.zOld = payload.z();
                    entity.xo = payload.x();
                    entity.yo = payload.y();
                    entity.zo = payload.z();
                }
            }
        });
    }

    public static void handleFatalisParticle(FatalisParticlePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // 既存の複雑なパーティクル生成ロジックを ClientVisualEffectHandler 等に委譲することを推奨
            ClientVisualEffectHandler.handleFatalisParticle(payload);
        });
    }

    public static void handleParticleSpawn(ParticleSpawnPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientVisualEffectHandler.handleParticleSpawn(payload);
        });
    }

    public static void handleComboSync(ComboSyncPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientVisualEffectHandler.setComboData(payload.comboCount(), payload.comboBonus());
        });
    }

    public static void handleForceLook(ForceLookPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.setYRot(payload.yaw());
                mc.player.setXRot(payload.pitch());
                mc.player.yRotO = payload.yaw();
                mc.player.xRotO = payload.pitch();
            }
        });
    }

    public static void handlePlayerAnim(PlayerAnimPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientVisualEffectHandler.handlePlayerAnim(payload.entityId(), payload.animName());
        });
    }

    public static void handleSlashEffect(SlashEffectPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientVisualEffectHandler.addSlash(payload.x(), payload.y(), payload.z(), payload.yaw(), payload.pitch(), payload.effectType());
        });
    }

    public static void handleAoeEffect(AoeEffectPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientVisualEffectHandler.addAoe(payload.x(), payload.y(), payload.z(), payload.x2(), payload.y2(), payload.z2(), payload.aoeType(), payload.size(), payload.size2(), payload.duration(), payload.color());
        });
    }
}
