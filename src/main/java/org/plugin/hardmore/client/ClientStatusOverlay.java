package org.plugin.hardmore.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.UseAnim;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.network.packet.DetailedEntityStatusPacket;
import org.plugin.hardmore.network.packet.RequestDetailedStatusPacket;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.entity.projectile.ProjectileUtil;

@EventBusSubscriber(modid = Hardmore.MODID, value = Dist.CLIENT)
public class ClientStatusOverlay {

    public static class EntityStatus {
        public float toughness;
        public float maxToughness;
        public float laceration;
        public float weakness;
        public int lacerationLevel;
        public int weaknessLevel;
        public int lacerationDuration;
        public int weaknessDuration;
        public long lastUpdate;

        public EntityStatus(float toughness, float maxToughness, float laceration, float weakness, int lacerationLevel, int weaknessLevel, int lacerationDuration, int weaknessDuration) {
            this.toughness = toughness;
            this.maxToughness = maxToughness;
            this.laceration = laceration;
            this.weakness = weakness;
            this.lacerationLevel = lacerationLevel;
            this.weaknessLevel = weaknessLevel;
            this.lacerationDuration = lacerationDuration;
            this.weaknessDuration = weaknessDuration;
            this.lastUpdate = System.currentTimeMillis();
        }
    }

    public static class DetailedStatus {
        public int entityId;
        public String name;
        public String mobType;
        public String hostility;
        public float hpRatio;
        public float attack;
        public float detectionRange;
        public int minCooldown;
        public int maxCooldown;
        public boolean isBoss;
        public double score;
        public List<String> skills;
        public long lastUpdate;

        public DetailedStatus(DetailedEntityStatusPacket payload) {
            this.entityId = payload.entityId();
            this.name = payload.name();
            this.mobType = payload.mobType();
            this.hostility = payload.hostility();
            this.hpRatio = payload.hpRatio();
            this.attack = payload.attack();
            this.detectionRange = payload.detectionRange();
            this.minCooldown = payload.minCooldown();
            this.maxCooldown = payload.maxCooldown();
            this.isBoss = payload.isBoss();
            this.score = payload.score();
            this.skills = payload.skills();
            this.lastUpdate = System.currentTimeMillis();
        }
    }

    private static final Map<Integer, EntityStatus> cache = new HashMap<>();
    private static final Map<Integer, DetailedStatus> detailedCache = new HashMap<>();
    private static int requestCooldown = 0;

    public static void updateStatus(int entityId, float toughness, float maxToughness, float laceration, float weakness, int lacerationLevel, int weaknessLevel, int lacerationDuration, int weaknessDuration) {
        cache.put(entityId, new EntityStatus(toughness, maxToughness, laceration, weakness, lacerationLevel, weaknessLevel, lacerationDuration, weaknessDuration));
    }

    public static void updateDetailedStatus(DetailedEntityStatusPacket payload) {
        detailedCache.put(payload.entityId(), new DetailedStatus(payload));
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;

        Entity targetEntity = mc.crosshairPickEntity;
        if (targetEntity == null && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult entityHit) {
            targetEntity = entityHit.getEntity();
        }

        // Spyglass long-range raycast
        if (mc.player.isUsingItem() && mc.player.getUseItem().getUseAnimation() == UseAnim.SPYGLASS) {
            double reach = 512.0; // Unlimited distance for spyglass
            Vec3 eyePos = mc.player.getEyePosition(event.getPartialTick().getRealtimeDeltaTicks());
            Vec3 viewVec = mc.player.getViewVector(event.getPartialTick().getRealtimeDeltaTicks());
            Vec3 reachVec = eyePos.add(viewVec.scale(reach));
            AABB searchArea = mc.player.getBoundingBox().expandTowards(viewVec.scale(reach)).inflate(2.0);
            
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                mc.player, eyePos, reachVec, searchArea, 
                e -> !e.isSpectator() && e.isPickable() && e instanceof LivingEntity, 
                reach * reach
            );
            if (hit != null) {
                targetEntity = hit.getEntity();
            }
        }

        if (targetEntity instanceof LivingEntity target) {
            // Spyglass detailed info request
            if (mc.player.isUsingItem() && mc.player.getUseItem().getUseAnimation() == UseAnim.SPYGLASS) {
                if (requestCooldown <= 0) {
                    PacketDistributor.sendToServer(new RequestDetailedStatusPacket(target.getId()));
                    requestCooldown = 15;
                }
            }
            if (requestCooldown > 0) requestCooldown--;

            EntityStatus status = cache.get(target.getId());
            if (status == null) {
                net.minecraft.nbt.CompoundTag data = target.getPersistentData();
                if (data.contains("hardmore_toughness_max")) {
                    status = new EntityStatus(
                        data.getFloat("hardmore_toughness_accumulation"),
                        data.getFloat("hardmore_toughness_max"),
                        data.getFloat("hardmore_laceration_accumulation"),
                        data.getFloat("hardmore_weakness_accumulation"),
                        data.getInt("hardmore_laceration_level"),
                        data.getInt("hardmore_weakness_level"),
                        data.getInt("hardmore_laceration_duration"),
                        data.getInt("hardmore_weakness_duration")
                    );
                }
            }

            int screenWidth = mc.getWindow().getGuiScaledWidth();
            int screenHeight = mc.getWindow().getGuiScaledHeight();

            int centerX = screenWidth / 2;
            int centerY = screenHeight / 2;

            int x = centerX + 10;
            int y = centerY + 10;

            // Detailed Spyglass Info Rendering
            if (mc.player.isUsingItem() && mc.player.getUseItem().getUseAnimation() == UseAnim.SPYGLASS) {
                DetailedStatus detailed = detailedCache.get(target.getId());
                if (detailed != null && (System.currentTimeMillis() - detailed.lastUpdate < 3000)) {
                    renderDetailedInfo(event, x + 70, y, detailed);
                }
            }

            int barOffset = 0;

            if (status != null) {
                if (status.toughness > 0.01f || status.maxToughness > 0) {
                    renderBar(event, x, y + barOffset, status.toughness, status.maxToughness, 0xFFFFFFFF, 0xFFFFD700, "Break", 0);
                    barOffset += 10;
                }

                float lacThreshold = (float) (target.getMaxHealth() * 0.7);
                if (status.laceration > 0.01f || status.lacerationLevel > 0) {
                    String label = "Laceration";
                    if (status.lacerationLevel > 0) label += " Lv." + status.lacerationLevel;
                    renderBar(event, x, y + barOffset, status.laceration, lacThreshold, 0xFF550000, 0xFFFF0000, label, status.lacerationDuration);
                    barOffset += 10;
                }
                
                if (status.weakness > 0.01f || status.weaknessLevel > 0) {
                     String label = "Weakness";
                     if (status.weaknessLevel > 0) label += " Lv." + status.weaknessLevel;
                     renderBar(event, x, y + barOffset, status.weakness, 100f, 0xFF220022, 0xFFAA00AA, label, status.weaknessDuration);
                }
            }
        }

        if (mc.level.getGameTime() % 100 == 0) {
            cache.entrySet().removeIf(entry -> {
                boolean timeout = System.currentTimeMillis() - entry.getValue().lastUpdate > 10000;
                boolean entityExists = mc.level.getEntity(entry.getKey()) != null;
                return timeout || !entityExists;
            });
            detailedCache.entrySet().removeIf(entry -> {
                boolean timeout = System.currentTimeMillis() - entry.getValue().lastUpdate > 10000;
                boolean entityExists = mc.level.getEntity(entry.getKey()) != null;
                return timeout || !entityExists;
            });
        }
    }

    private static void renderDetailedInfo(RenderGuiEvent.Post event, int x, int y, DetailedStatus status) {
        Minecraft mc = Minecraft.getInstance();
        List<String> lines = new ArrayList<>();
        lines.add("§b§l[ Target Analysis ]§r");
        lines.add("§7Name: §f" + status.name);
        lines.add("§7Type: §f" + status.mobType);
        
        String hostilityColor = status.hostility.contains("Aggressive") ? "§c" : "§a";
        lines.add("§7Hostility: " + hostilityColor + status.hostility);
        
        float hpP = status.hpRatio * 100;
        String hpColor = hpP > 50 ? "§a" : (hpP > 20 ? "§e" : "§c");
        lines.add(String.format("§7Health: %s%.1f%%", hpColor, hpP));
        
        lines.add(String.format("§7Attack: §6%.1f", status.attack));
        lines.add(String.format("§7Detection: §9%.1fm", status.detectionRange));
        lines.add(String.format("§7Skill CD: §d%.1fs §7- §d%.1fs", status.minCooldown / 20.0, status.maxCooldown / 20.0));
        
        // Only show boss info if it's actually a boss
        if (status.isBoss) {
            lines.add("");
            lines.add(String.format("§e§lBoss Score: §f§l%.0f§r", status.score));
            if (!status.skills.isEmpty()) {
                lines.add("§6§nAdditional Skills:§r");
                for (String skill : status.skills) {
                    lines.add(" §7> §f" + skill);
                }
            }
        }

        int currentY = y;
        event.getGuiGraphics().pose().pushPose();
        event.getGuiGraphics().pose().scale(0.75f, 0.75f, 0.75f);
        float scale = 0.75f;
        int scaledX = (int) (x / scale);
        int scaledY = (int) (currentY / scale);

        for (String line : lines) {
            event.getGuiGraphics().drawString(mc.font, line, scaledX, scaledY, 0xFFFFFFFF, true);
            scaledY += 10;
        }
        event.getGuiGraphics().pose().popPose();
    }

    private static void renderBar(RenderGuiEvent.Post event, int x, int y, float value, float max, int bgColor, int barColor, String label, int durationTicks) {
        int width = 60;
        int height = 4;
        Minecraft mc = Minecraft.getInstance();

        event.getGuiGraphics().fill(x, y, x + width, y + height, 0xAA000000);
        
        int fillWidth = (int) (width * (Math.min(value, max) / Math.max(1, max)));
        if (fillWidth > 0) {
            event.getGuiGraphics().fill(x, y, x + fillWidth, y + height, barColor);
        }

        String finalLabel = label;
        if (durationTicks > 0) {
            int seconds = durationTicks / 20;
            finalLabel += " (" + seconds + "s)";
        }

        event.getGuiGraphics().pose().pushPose();
        event.getGuiGraphics().pose().scale(0.5f, 0.5f, 0.5f);
        event.getGuiGraphics().drawString(mc.font, finalLabel, x * 2, y * 2 - 8, 0xFFFFFFFF, true);
        event.getGuiGraphics().pose().popPose();
    }
}
