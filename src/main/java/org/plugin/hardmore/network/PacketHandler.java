package org.plugin.hardmore.network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.items.GunItem;
import org.plugin.hardmore.network.packet.*;

import java.util.ArrayList;
import java.util.List;

public class PacketHandler {
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(Hardmore.MODID);

        // Clientbound Packets
        registrar.playToClient(EntityStatusSyncPacket.TYPE, EntityStatusSyncPacket.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleEntityStatusSync(payload, context);
                    }
                }
        );

        registrar.playToClient(DragonBGMPacket.TYPE, DragonBGMPacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleDragonBGM(payload, context);
                    }
                }
        );

        registrar.playToClient(FatalisFlameActivePacket.TYPE, FatalisFlameActivePacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleFatalisFlameActive(payload, context);
                    }
                }
        );

        registrar.playToClient(ScreenShakePacket.TYPE, ScreenShakePacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleScreenShake(payload, context);
                    }
                }
        );

        registrar.playToClient(DragonPositionSyncPacket.TYPE, DragonPositionSyncPacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleDragonPositionSync(payload, context);
                    }
                }
        );

        registrar.playToClient(FatalisParticlePacket.TYPE, FatalisParticlePacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleFatalisParticle(payload, context);
                    }
                }
        );

        registrar.playToClient(ParticleSpawnPacket.TYPE, ParticleSpawnPacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleParticleSpawn(payload, context);
                    }
                }
        );

        registrar.playToClient(ComboSyncPacket.TYPE, ComboSyncPacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleComboSync(payload, context);
                    }
                }
        );

        registrar.playToClient(ForceLookPacket.TYPE, ForceLookPacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleForceLook(payload, context);
                    }
                }
        );

        registrar.playToClient(PlayerAnimPacket.TYPE, PlayerAnimPacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handlePlayerAnim(payload, context);
                    }
                }
        );

        registrar.playToClient(SlashEffectPacket.TYPE, SlashEffectPacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleSlashEffect(payload, context);
                    }
                }
        );

        registrar.playToClient(AoeEffectPacket.TYPE, AoeEffectPacket.CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleAoeEffect(payload, context);
                    }
                }
        );

        registrar.playToClient(DetailedEntityStatusPacket.TYPE, DetailedEntityStatusPacket.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLLoader.getDist() == Dist.CLIENT) {
                        ClientPacketHandler.handleDetailedEntityStatus(payload, context);
                    }
                }
        );

        // Serverbound Packets
        registrar.playToServer(RequestDetailedStatusPacket.TYPE, RequestDetailedStatusPacket.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    net.minecraft.server.level.ServerPlayer player = (net.minecraft.server.level.ServerPlayer) context.player();
                    net.minecraft.world.entity.Entity entity = player.level().getEntity(payload.entityId());
                    if (entity instanceof Mob mob) {
                        handleRequestDetailedStatus(player, mob);
                    }
                })
        );

        registrar.playToServer(ReloadPacket.TYPE, ReloadPacket.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    net.minecraft.server.level.ServerPlayer player = (net.minecraft.server.level.ServerPlayer) context.player();
                    if (player.getMainHandItem().getItem() instanceof GunItem gun) {
                        gun.Reload(player.getMainHandItem(), (ServerLevel) player.level(), player);
                    } else if (player.getOffhandItem().getItem() instanceof GunItem offGun) {
                        offGun.Reload(player.getOffhandItem(), (ServerLevel) player.level(), player);
                    }
                })
        );

        registrar.playToServer(PlayerActionPacket.TYPE, PlayerActionPacket.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    net.minecraft.server.level.ServerPlayer player = (net.minecraft.server.level.ServerPlayer) context.player();
                    org.plugin.hardmore.player.PlayerActionManager.handleActionRequest(player, payload.actionId());
                })
        );
    }

    private static void handleRequestDetailedStatus(net.minecraft.server.level.ServerPlayer player, Mob mob) {
        String name = mob.getName().getString();
        String mobType = mob.getType().getDescription().getString();
        String hostility = "Neutral";
        if (mob.getTarget() != null) {
            hostility = mob.getTarget() == player ? "Aggressive (You)" : "Aggressive (" + mob.getTarget().getName().getString() + ")";
        }

        float hpRatio = mob.getHealth() / mob.getMaxHealth();
        float attack = (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float detectionRange = (float) mob.getAttributeValue(Attributes.FOLLOW_RANGE);

        int minCooldown = 0;
        int maxCooldown = 0;
        boolean isBoss = false;
        double score = 0;
        List<String> skills = new ArrayList<>();

        int level = 1;
        for (String tag : mob.getTags()) {
            if (tag.startsWith("hardmore_boss_level_")) {
                try {
                    level = Integer.parseInt(tag.substring("hardmore_boss_level_".length()));
                    isBoss = true;
                } catch (NumberFormatException ignored) {}
                break;
            }
        }

        if (mob.getTags().contains("hardmore_strengthened")) {
            isBoss = true;
        }

        // Skill info
        for (net.minecraft.world.entity.ai.goal.Goal goal : mob.goalSelector.getAvailableGoals()) {
            if (goal instanceof SkillHandler handler) {
                minCooldown = Math.max(handler.SkillProgress.getModifiedMin(), handler.minimumModifiredCooldown);
                maxCooldown = Math.max(handler.SkillProgress.getModifiedMax(), handler.minimumModifiredCooldown);
                for (AbstractSkill skill : handler.skills) {
                    skills.add(skill.getClass().getSimpleName().replace("Skill", "").replace("Action", ""));
                }
                break;
            }
        }

        if (isBoss) {
            score = (mob.getMaxHealth() * 50.0) + (mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * 30.0) + (mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 100.0) + (level * 10.0);
        }

        PacketDistributor.sendToPlayer(player, new DetailedEntityStatusPacket(
                mob.getId(),
                name,
                mobType,
                hostility,
                hpRatio,
                attack,
                detectionRange,
                minCooldown,
                maxCooldown,
                isBoss,
                score,
                skills
        ));
    }
}
