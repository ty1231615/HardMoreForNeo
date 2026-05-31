package org.plugin.hardmore.handler;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.network.packet.DragonBGMPacket;

import java.util.*;

public class BossHandler {
    private static final Map<UUID, ServerBossEvent> BOSS_BARS = new HashMap<>();

    public static float handleWitherDamageScaling(WitherBoss wither, DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) return amount;
        float multiplier = (wither.getHealth() / wither.getMaxHealth() >= 0.5) ? 0.5F : 0.35F;
        return amount * multiplier;
    }

    public static float handleDragonDamageScaling(EnderDragon dragon, DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) return amount;
        
        if (dragon.getTags().contains("hardmore_no_healing") || dragon.getHealth() <= dragon.getMaxHealth() * 0.1F) {
            dragon.addTag("hardmore_no_healing");
            return 2.0F;
        }

        if (source.getEntity() != dragon) {
            for (net.minecraft.world.entity.ai.goal.Goal goal : dragon.goalSelector.getAvailableGoals()) {
                if (goal instanceof SkillHandler handler) {
                    handler.SkillProgress.increase((int) (amount * 5.0F));
                }
            }
        }
        return amount;
    }

    public static void tickBossBars(ServerLevel world) {
        for (Map.Entry<UUID, ServerBossEvent> entry : new HashMap<>(BOSS_BARS).entrySet()) {
            UUID uuid = entry.getKey();
            ServerBossEvent bossBar = entry.getValue();
            LivingEntity entity = (LivingEntity) world.getEntity(uuid);

            if (entity != null && entity.isAlive()) {
                bossBar.setProgress(entity.getHealth() / entity.getMaxHealth());
                Set<Player> currentPlayers = new HashSet<>(bossBar.getPlayers());
                
                double range = (entity instanceof EnderDragon) ? 250.0 : 50.0;
                List<Player> nearbyPlayers = entity.level().getEntitiesOfClass(Player.class, entity.getBoundingBox().inflate(range));
                
                for (Player player : nearbyPlayers) {
                    if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                        bossBar.addPlayer(serverPlayer);
                        currentPlayers.remove(player);
                    }
                }
                for (Player player : currentPlayers) {
                    if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) bossBar.removePlayer(serverPlayer);
                }
            } else if (world.getEntity(uuid) == null) {
                // If the entity is not in this world, we don't remove it yet as it might be in another world
            } else {
                bossBar.removeAllPlayers();
                BOSS_BARS.remove(uuid);
            }
        }
    }

    public static void initBossBar(Mob entity, int level) {
        if (entity instanceof net.minecraft.world.entity.TamableAnimal) return;
        if (!(entity instanceof net.minecraft.world.entity.monster.Enemy) && !(entity instanceof net.minecraft.world.entity.NeutralMob)) return;

        Component name = Component.literal("[Lv." + level + "] ").append(entity.getType().getDescription())
                .withStyle(style -> style.withColor(0xFF0000).withBold(true));
        BossEvent.BossBarColor color = BossEvent.BossBarColor.RED;

        if (entity instanceof EnderDragon) {
            name = Component.literal("Ender Dragon").withStyle(style -> style.withColor(net.minecraft.ChatFormatting.GOLD).withBold(true));
        }

        ServerBossEvent bossBar = new ServerBossEvent(name, color, BossEvent.BossBarOverlay.NOTCHED_10);
        BOSS_BARS.put(entity.getUUID(), bossBar);
    }

    public static void removeBossBar(UUID uuid) {
        ServerBossEvent bossBar = BOSS_BARS.remove(uuid);
        if (bossBar != null) bossBar.removeAllPlayers();
    }
}
