package org.plugin.hardmore.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.HardmoreSound;
import org.plugin.hardmore.network.packet.AoeEffectPacket;
import org.plugin.hardmore.network.packet.FatalisParticlePacket;
import org.plugin.hardmore.network.packet.ParticleSpawnPacket;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;

import java.util.*;

@EventBusSubscriber(modid = Hardmore.MODID, value = Dist.CLIENT)
public class ClientVisualEffectHandler {
    private static final ResourceLocation FIRE_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/fire_0.png");
    private static final List<SlashInstance> SLASHES = new ArrayList<>();
    private static final List<AoeInstance> AOES = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static int comboCount = 0;
    private static float comboBonus = 0;
    private static boolean nextSlashDirection = false;

    public static void setComboData(int count, float bonus) {
        comboCount = count;
        comboBonus = bonus;
    }

    public static void addSlash(double x, double y, double z, float yaw, float pitch, int effectType) {
        SLASHES.add(new SlashInstance(new Vec3(x, y, z), yaw, pitch, effectType, nextSlashDirection));
        nextSlashDirection = !nextSlashDirection;
    }

    public static void addAoe(double x, double y, double z, double x2, double y2, double z2, int type, float size, float size2, int duration, int color) {
        Vec3 start = new Vec3(x, y, z);
        Vec3 end = new Vec3(x2, y2, z2);
        for (AoeInstance aoe : AOES) {
            if (aoe.type == type && aoe.start.distanceToSqr(start) < 0.01 && aoe.end.distanceToSqr(end) < 0.01 && Math.abs(aoe.size - size) < 0.01) {
                aoe.refresh(duration);
                return;
            }
        }
        AOES.add(new AoeInstance(start, end, type, size, size2, duration, color));
    }

    public static void handlePlayerAnim(int entityId, String animName) {
        if (Minecraft.getInstance().level != null) {
            Entity entity = Minecraft.getInstance().level.getEntity(entityId);
            if (entity instanceof AbstractClientPlayer player) {
                PlayerAnimatorHandler.playAnimation(player, animName);
            }
        }
    }

    public static void handleFatalisParticle(FatalisParticlePacket payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        int layer = payload.layerType();
        int baseDensity;
        
        if (layer == 1) { 
            baseDensity = (int)(payload.density() * 5); 
        } else if (layer == 3) { 
            baseDensity = 1; 
        } else { 
            baseDensity = Math.random() < 0.3 ? 1 : 0; 
        }
        
        if (mc.options.particles().get() == ParticleStatus.MINIMAL) baseDensity = Math.min(baseDensity, 1);
        if (mc.options.particles().get() == ParticleStatus.DECREASED) baseDensity = Math.max(0, baseDensity - 1);

        float intensity = payload.intensity();

        for (int i = 0; i < baseDensity; i++) {
            net.minecraft.core.particles.ParticleOptions particleType = switch (layer) {
                case 1 -> {
                    double r = Math.random();
                    if (intensity < 0.3F) {
                        yield r < 0.6 ? ParticleTypes.LARGE_SMOKE : (r < 0.9 ? ParticleTypes.SMOKE : ParticleTypes.SQUID_INK);
                    } else if (intensity < 0.7F) {
                        yield r < 0.5 ? ParticleTypes.FLAME : (r < 0.8 ? ParticleTypes.SMALL_FLAME : ParticleTypes.LARGE_SMOKE);
                    } else {
                        double soulChance = (intensity - 0.7) / 0.3;
                        yield r < soulChance ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
                    }
                }
                case 2 -> {
                    double r = Math.random();
                    if (intensity > 0.7F) {
                        yield r < 0.7 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SOUL_FIRE_FLAME;
                    } else {
                        yield r < 0.7 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME;
                    }
                }
                case 3 -> {
                    double r = Math.random();
                    if (intensity > 0.8F) {
                        yield r < 0.4 ? ParticleTypes.SOUL : (r < 0.7 ? ParticleTypes.DRAGON_BREATH : (r < 0.9 ? ParticleTypes.FLASH : ParticleTypes.POOF));
                    } else if (intensity > 0.4F) {
                        yield r < 0.5 ? ParticleTypes.DRAGON_BREATH : (r < 0.8 ? ParticleTypes.FLAME : ParticleTypes.FLASH);
                    } else {
                        yield r < 0.7 ? ParticleTypes.SMOKE : ParticleTypes.LARGE_SMOKE;
                    }
                }
                default -> {
                    double r = Math.random();
                    if (intensity > 0.7F) {
                        yield r < 0.4 ? ParticleTypes.SOUL_FIRE_FLAME : (r < 0.7 ? ParticleTypes.SOUL : (r < 0.9 ? ParticleTypes.GLOW : ParticleTypes.GLOW_SQUID_INK));
                    } else {
                        yield r < 0.4 ? ParticleTypes.FLAME : (r < 0.7 ? ParticleTypes.SMALL_FLAME : (r < 0.9 ? ParticleTypes.LAVA : ParticleTypes.SMOKE));
                    }
                }
            };

            double spread = layer == 1 ? 1.5 : 0.4;
            double ox = (Math.random() - 0.5) * spread;
            double oy = (Math.random() - 0.5) * spread;
            double oz = (Math.random() - 0.5) * spread;
            
            double velocityScale = (layer == 1 ? 3.5 : 1.5) + Math.random() * 2.5;
            double rvx = payload.vx() * velocityScale;
            double rvy = payload.vy() * velocityScale;
            double rvz = payload.vz() * velocityScale;

            mc.level.addParticle(particleType, true,
                    payload.x() + ox, payload.y() + oy, payload.z() + oz, 
                    rvx, rvy, rvz);
        }
    }

    public static void handleParticleSpawn(ParticleSpawnPacket payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (int i = 0; i < payload.count(); i++) {
                double ox = (Math.random() - 0.5) * payload.spread() * 2;
                double oy = (Math.random() - 0.5) * payload.spread() * 2;
                double oz = (Math.random() - 0.5) * payload.spread() * 2;
                mc.level.addParticle(ParticleTypes.EXPLOSION, true,
                        payload.x() + ox, payload.y() + oy, payload.z() + oz, 
                        payload.vx(), payload.vy(), payload.vz());
            }
        }
    }

    private static float shakeIntensity = 0.0f;
    private static int shakeTicks = 0;
    private static float fatalisFlameIntensity = 0.0f;

    public static void setScreenShake(float intensity, int duration) {
        shakeIntensity = intensity;
        shakeTicks = duration;
    }

    public static void setFatalisFlameIntensity(float intensity) {
        fatalisFlameIntensity = intensity;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            PlayerAnimatorHandler.clientTick(mc.player);
        }

        if (shakeTicks > 0) {
            shakeTicks--;
        } else {
            shakeIntensity = 0.0f;
        }
        // 強度を徐々に減衰させて自然な戻りを作る
        fatalisFlameIntensity = Math.max(0.0f, fatalisFlameIntensity - 0.05f);

        HardmoreSound.ClientSoundHandler.tick();
    }

    @SubscribeEvent
    public static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
        if (fatalisFlameIntensity > 0) {
            float intensity = fatalisFlameIntensity;
            // 強度に応じた激しい揺れ（Roll方向にも揺らすことで緊張感を出す）
            float time = (float)Minecraft.getInstance().level.getGameTime() + (float)event.getPartialTick();
            float roll = (float)Math.sin(time * 0.8f) * 2.0f * intensity;
            float pitch = (float)Math.cos(time * 1.2f) * 1.5f * intensity;
            float yaw = (float)Math.sin(time * 1.0f) * 1.5f * intensity;
            
            event.setRoll(event.getRoll() + roll);
            event.setPitch(event.getPitch() + pitch);
            event.setYaw(event.getYaw() + yaw);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (fatalisFlameIntensity > 0) {
            // 強度に応じて視野角(FOV)を広げ、吸い込まれるような感覚を出す
            double fovIncrease = fatalisFlameIntensity * 15.0;
            event.setFOV(event.getFOV() + fovIncrease);
        }
    }

    public static void renderComboHUD(net.minecraft.client.gui.GuiGraphics guiGraphics, net.minecraft.client.DeltaTracker deltaTracker) {
        if (comboCount <= 0) return;

        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        String text = comboCount + " COMBO!";
        
        // 実際のボーナス倍率を表示 (例: comboCount=10, comboBonus=0.05 なら +50% DMG BONUS)
        int bonusPercent = Math.round(comboCount * comboBonus * 100);
        String bonusText = "+" + bonusPercent + "% DMG BONUS";

        int x = width / 2 + 100;
        int y = height / 2 - 20;

        guiGraphics.drawString(mc.font, text, x, y, 0xFFFFCC00, true);
        guiGraphics.drawString(mc.font, bonusText, x, y + 10, 0xFF00FFFF, true);
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (HardmoreSound.ClientSoundHandler.isFatalisFlameActive() && 
            HardmoreSound.ClientSoundHandler.getFatalisFlameType() == 0) {
            int timer = HardmoreSound.ClientSoundHandler.getFatalisFlameTimer();
            float intensity = 0.0f;
            if (timer < 300) {
                intensity = Mth.clamp((300 - timer) / 200.0f, 0.0f, 1.0f);
            }
            if (intensity > 0) {
                float r = event.getRed();
                float g = event.getGreen();
                float b = event.getBlue();
                event.setRed(Mth.lerp(intensity, r, 0.6f));
                event.setGreen(Mth.lerp(intensity, g, 0.05f));
                event.setBlue(Mth.lerp(intensity, b, 0.02f));
            }
        }
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (HardmoreSound.ClientSoundHandler.isFatalisFlameActive() && 
            HardmoreSound.ClientSoundHandler.getFatalisFlameType() == 0) {
            int timer = HardmoreSound.ClientSoundHandler.getFatalisFlameTimer();
            float intensity = 0.0f;
            if (timer < 300) {
                intensity = Mth.clamp((300 - timer) / 200.0f, 0.0f, 1.0f);
            }
            if (intensity > 0) {
                float startDist = event.getFarPlaneDistance() * (1.0f - 0.7f * intensity);
                float endDist = event.getFarPlaneDistance() * (1.0f - 0.4f * intensity);
                event.setNearPlaneDistance(startDist);
                event.setFarPlaneDistance(endDist);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY && 
            HardmoreSound.ClientSoundHandler.isFatalisFlameActive() && 
            HardmoreSound.ClientSoundHandler.getFatalisFlameType() == 0) {
            renderFireSky(event);
        }

        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            renderSlashes(event);
            renderAoes(event);
        }
    }

    private static void renderAoes(RenderLevelStageEvent event) {
        if (AOES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cameraPos = mc.gameRenderer.getMainCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        long gameTime = mc.level.getGameTime();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Iterator<AoeInstance> it = AOES.iterator();
        while (it.hasNext()) {
            AoeInstance aoe = it.next();
            if (aoe.render(poseStack, bufferBuilder, gameTime, partialTick)) {
                it.remove();
            }
        }
        MeshData mesh = bufferBuilder.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void renderSlashes(RenderLevelStageEvent event) {
        if (SLASHES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cameraPos = mc.gameRenderer.getMainCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        long gameTime = mc.level.getGameTime();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Iterator<SlashInstance> it = SLASHES.iterator();
        while (it.hasNext()) {
            SlashInstance slash = it.next();
            if (slash.render(poseStack, bufferBuilder, gameTime, partialTick)) {
                it.remove();
            }
        }
        MeshData mesh = bufferBuilder.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static class SlashInstance {
        private final Vec3 pos;
        private final float yaw;
        private final float pitch;
        private final int effectType;
        private final float randomRoll;
        private final long startTime;
        private final int comboAtStart;
        private final boolean flipDirection;
        private static final int MAX_AGE_TICKS = 10;

        public SlashInstance(Vec3 pos, float yaw, float pitch, int effectType, boolean flipDirection) {
            this.pos = pos;
            this.yaw = yaw;
            this.pitch = pitch;
            this.effectType = effectType;
            this.flipDirection = flipDirection;
            this.randomRoll = (RANDOM.nextFloat() - 0.5f) * 15.0f;
            this.startTime = Minecraft.getInstance().level.getGameTime();
            this.comboAtStart = comboCount;
        }

        public boolean render(PoseStack poseStack, BufferBuilder buffer, long gameTime, float partialTick) {
            float ageInTicks = (float)(gameTime - startTime) + partialTick;
            if (ageInTicks > MAX_AGE_TICKS) return true;
            
            poseStack.pushPose();
            poseStack.translate(pos.x, pos.y, pos.z);
            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
            
            float roll = flipDirection ? -randomRoll : randomRoll;
            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(roll));

            Matrix4f matrix = poseStack.last().pose();
            
            float comboFactor = Mth.clamp(comboAtStart / 20.0f, 0.0f, 1.0f);
            int r = (int) Mth.lerp(comboFactor, 220, 255);
            int g = (int) Mth.lerp(comboFactor, 245, 40);
            int b = (int) Mth.lerp(comboFactor, 255, 40);

            float innerRadiusBase = 1.6f;
            float outerRadiusBase = 6.0f;
            float baseMidRadius = (innerRadiusBase + outerRadiusBase) / 2.0f;
            float halfWidthMax = (outerRadiusBase - innerRadiusBase) / 2.0f;
            int segments = 48;

            if (effectType == 0 || effectType == 2) { // Vertical
                float xRot = flipDirection ? -pitch : pitch;
                poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(xRot));
                float totalAngle = (effectType == 0) ? 140.0f : 120.0f;
                float baseAngle = (effectType == 0) ? -(totalAngle/2) : -150.0f;
                
                for (int i = 0; i < segments; i++) {
                    float arcS = (float) i / segments;
                    float arcE = (float) (i + 1) / segments;
                    
                    float drawS = flipDirection ? (1.0f - arcS) : arcS;
                    float drawE = flipDirection ? (1.0f - arcE) : arcE;

                    float taperS = (float) Math.pow(Mth.sin((float)Math.pow(drawS, 0.7f) * (float)Math.PI), 1.5f);
                    float taperE = (float) Math.pow(Mth.sin((float)Math.pow(drawE, 0.7f) * (float)Math.PI), 1.5f);
                    
                    float midRS = baseMidRadius + (drawS - 0.5f) * 0.6f;
                    float midRE = baseMidRadius + (drawE - 0.5f) * 0.6f;

                    float segmentProgress = flipDirection ? drawS : (1.0f - drawS);
                    float segmentAge = ageInTicks - (segmentProgress * 2.5f);
                    float segmentAlpha = Mth.clamp(1.0f - (segmentAge / (MAX_AGE_TICKS - 2.5f)), 0.0f, 1.0f);
                    
                    if (segmentAlpha <= 0) continue;
                    int alphaBase = (int)(segmentAlpha * 255);

                    float angleStart = (float) Math.toRadians(baseAngle + (i * totalAngle / segments));
                    float angleEnd = (float) Math.toRadians(baseAngle + ((i + 1) * totalAngle / segments));
                    
                    renderBladeSegment(matrix, buffer, angleStart, angleEnd, midRS, midRE, halfWidthMax * taperS, halfWidthMax * taperE, r, g, b, alphaBase, true);
                }
            } else if (effectType == 1) { // Horizontal
                float totalAngle = 160.0f;
                for (int i = 0; i < segments; i++) {
                    float arcS = (float) i / segments;
                    float arcE = (float) (i + 1) / segments;
                    
                    float drawS = flipDirection ? (1.0f - arcS) : arcS;
                    float drawE = flipDirection ? (1.0f - arcE) : arcE;

                    float taperS = (float) Math.pow(Mth.sin((float)Math.pow(drawS, 0.7f) * (float)Math.PI), 1.5f);
                    float taperE = (float) Math.pow(Mth.sin((float)Math.pow(drawE, 0.7f) * (float)Math.PI), 1.5f);

                    float midRS = baseMidRadius + (drawS - 0.5f) * 0.6f;
                    float midRE = baseMidRadius + (drawE - 0.5f) * 0.6f;

                    float segmentProgress = flipDirection ? (1.0f - drawS) : drawS;
                    float segmentAge = ageInTicks - (segmentProgress * 2.5f);
                    float segmentAlpha = Mth.clamp(1.0f - (segmentAge / (MAX_AGE_TICKS - 2.5f)), 0.0f, 1.0f);
                    
                    if (segmentAlpha <= 0) continue;
                    int alphaBase = (int)(segmentAlpha * 255);

                    float angleStart = (float) Math.toRadians(-(totalAngle/2) + (i * totalAngle / segments));
                    float angleEnd = (float) Math.toRadians(-(totalAngle/2) + ((i + 1) * totalAngle / segments));
                    
                    renderBladeSegment(matrix, buffer, angleStart, angleEnd, midRS, midRE, halfWidthMax * taperS, halfWidthMax * taperE, r, g, b, alphaBase, false);
                }
            } else if (effectType == 3) { // Cross Slash (X-Shape)
                // First diagonal
                poseStack.pushPose();
                poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(45));
                renderSimpleArc(poseStack, buffer, ageInTicks, 140.0f, baseMidRadius, halfWidthMax, r, g, b, true);
                poseStack.popPose();
                // Second diagonal
                poseStack.pushPose();
                poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-45));
                renderSimpleArc(poseStack, buffer, ageInTicks, 140.0f, baseMidRadius, halfWidthMax, r, g, b, true);
                poseStack.popPose();
            } else if (effectType == 4) { // Spin/Circle Slash (360 degrees)
                float totalAngle = 360.0f;
                for (int i = 0; i < segments; i++) {
                    float arcS = (float) i / segments;
                    float arcE = (float) (i + 1) / segments;
                    
                    // Consistent width for a spin
                    float taperS = 1.0f;
                    float taperE = 1.0f;
                    
                    float segmentAlpha = Mth.clamp(1.0f - (ageInTicks / MAX_AGE_TICKS), 0.0f, 1.0f);
                    if (segmentAlpha <= 0) continue;
                    int alphaBase = (int)(segmentAlpha * 200);

                    float angleStart = (float) Math.toRadians(i * totalAngle / segments);
                    float angleEnd = (float) Math.toRadians((i + 1) * totalAngle / segments);
                    
                    renderBladeSegment(matrix, buffer, angleStart, angleEnd, baseMidRadius, baseMidRadius, halfWidthMax * 0.8f, halfWidthMax * 0.8f, r, g, b, alphaBase, false);
                }
            }
            poseStack.popPose();
            return false;
        }

        private void renderSimpleArc(PoseStack poseStack, BufferBuilder buffer, float age, float totalAngle, float midR, float halfW, int r, int g, int b, boolean vertical) {
            Matrix4f matrix = poseStack.last().pose();
            int segments = 24;
            for (int i = 0; i < segments; i++) {
                float arcS = (float) i / segments;
                float arcE = (float) (i + 1) / segments;
                float taperS = Mth.sin(arcS * (float)Math.PI);
                float taperE = Mth.sin(arcE * (float)Math.PI);
                
                float alpha = Mth.clamp(1.0f - (age / MAX_AGE_TICKS), 0.0f, 1.0f);
                int a = (int)(alpha * 255);
                
                float angleStart = (float) Math.toRadians(-(totalAngle/2) + (i * totalAngle / segments));
                float angleEnd = (float) Math.toRadians(-(totalAngle/2) + ((i + 1) * totalAngle / segments));
                
                renderBladeSegment(matrix, buffer, angleStart, angleEnd, midR, midR, halfW * taperS, halfW * taperE, r, g, b, a, vertical);
            }
        }

        private void renderBladeSegment(Matrix4f matrix, BufferBuilder buffer, 
                                     float angleS, float angleE, 
                                     float midRS, float midRE, float halfWS, float halfWE,
                                     int r, int g, int b, int alpha, boolean vertical) {
            float sCos = (float) Math.cos(angleS);
            float sSin = (float) Math.sin(angleS);
            float eCos = (float) Math.cos(angleE);
            float eSin = (float) Math.sin(angleE);

            int aCore = alpha;
            int aGlow = (int)(alpha * 0.5f);
            
            float coreS = halfWS * 0.15f;
            float coreE = halfWE * 0.15f;

            if (vertical) {
                buffer.addVertex(matrix, 0, sSin * (midRS - coreS), sCos * (midRS - coreS)).setColor(255, 255, 255, aCore);
                buffer.addVertex(matrix, 0, sSin * (midRS + coreS), sCos * (midRS + coreS)).setColor(255, 255, 255, aCore);
                buffer.addVertex(matrix, 0, eSin * (midRE + coreE), eCos * (midRE + coreE)).setColor(255, 255, 255, aCore);
                buffer.addVertex(matrix, 0, eSin * (midRE - coreE), eCos * (midRE - coreE)).setColor(255, 255, 255, aCore);
                
                buffer.addVertex(matrix, 0, sSin * (midRS - halfWS), sCos * (midRS - halfWS)).setColor(r, g, b, 0);
                buffer.addVertex(matrix, 0, sSin * (midRS - coreS), sCos * (midRS - coreS)).setColor(r, g, b, aGlow);
                buffer.addVertex(matrix, 0, eSin * (midRE - coreE), eCos * (midRE - coreE)).setColor(r, g, b, aGlow);
                buffer.addVertex(matrix, 0, eSin * (midRE - halfWE), eCos * (midRE - halfWE)).setColor(r, g, b, 0);
                
                buffer.addVertex(matrix, 0, sSin * (midRS + coreS), sCos * (midRS + coreS)).setColor(r, g, b, aGlow);
                buffer.addVertex(matrix, 0, sSin * (midRS + halfWS), sCos * (midRS + halfWS)).setColor(r, g, b, 0);
                buffer.addVertex(matrix, 0, eSin * (midRE + halfWE), eCos * (midRE + halfWE)).setColor(r, g, b, 0);
                buffer.addVertex(matrix, 0, eSin * (midRE + coreE), eCos * (midRE + coreE)).setColor(r, g, b, aGlow);
            } else {
                buffer.addVertex(matrix, sSin * (midRS - coreS), 0, sCos * (midRS - coreS)).setColor(255, 255, 255, aCore);
                buffer.addVertex(matrix, sSin * (midRS + coreS), 0, sCos * (midRS + coreS)).setColor(255, 255, 255, aCore);
                buffer.addVertex(matrix, eSin * (midRE + coreE), 0, eCos * (midRE + coreE)).setColor(255, 255, 255, aCore);
                buffer.addVertex(matrix, eSin * (midRE - coreE), 0, eCos * (midRE - coreE)).setColor(255, 255, 255, aCore);
                
                buffer.addVertex(matrix, sSin * (midRS - halfWS), 0, sCos * (midRS - halfWS)).setColor(r, g, b, 0);
                buffer.addVertex(matrix, sSin * (midRS - coreS), 0, sCos * (midRS - coreS)).setColor(r, g, b, aGlow);
                buffer.addVertex(matrix, eSin * (midRE - coreE), 0, eCos * (midRE - coreE)).setColor(r, g, b, aGlow);
                buffer.addVertex(matrix, eSin * (midRE - halfWE), 0, eCos * (midRE - halfWE)).setColor(r, g, b, 0);
                
                buffer.addVertex(matrix, sSin * (midRS + coreS), 0, sCos * (midRS + coreS)).setColor(r, g, b, aGlow);
                buffer.addVertex(matrix, sSin * (midRS + halfWS), 0, sCos * (midRS + halfWS)).setColor(r, g, b, 0);
                buffer.addVertex(matrix, eSin * (midRE + halfWE), 0, eCos * (midRE + halfWE)).setColor(r, g, b, 0);
                buffer.addVertex(matrix, eSin * (midRE + coreE), 0, eCos * (midRE + coreE)).setColor(r, g, b, aGlow);
            }
        }
    }

    private static void renderFireSky(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        long time = mc.level.getGameTime();
        float timeOffset = (time + partialTick) * 0.05f;
        int timer = HardmoreSound.ClientSoundHandler.getFatalisFlameTimer();
        float intensity = Mth.clamp((400 - timer) / 200.0f, 0.0f, 1.0f);
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, FIRE_TEXTURE);
        float alpha = (0.3f + Mth.sin(timeOffset * 0.5f) * 0.1f) * intensity;
        RenderSystem.setShaderColor(1.0f, 0.3f * intensity, 0.1f * intensity, alpha);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float size = 150.0f, y = 50.0f;
        Matrix4f matrix = poseStack.last().pose();
        float uvOffset = timeOffset % 1.0f;
        bufferBuilder.addVertex(matrix, -size, y + size, -size).setUv(0 + uvOffset, 0);
        bufferBuilder.addVertex(matrix, size, y + size, -size).setUv(4 + uvOffset, 0);
        bufferBuilder.addVertex(matrix, size, y - size, -size).setUv(4 + uvOffset, 4);
        bufferBuilder.addVertex(matrix, -size, y - size, -size).setUv(0 + uvOffset, 4);
        bufferBuilder.addVertex(matrix, -size, y - size, size).setUv(0 - uvOffset, 4);
        bufferBuilder.addVertex(matrix, size, y - size, size).setUv(4 - uvOffset, 4);
        bufferBuilder.addVertex(matrix, size, y + size, size).setUv(4 - uvOffset, 0);
        bufferBuilder.addVertex(matrix, -size, y + size, size).setUv(0 - uvOffset, 0);
        bufferBuilder.addVertex(matrix, size, y - size, -size).setUv(0, 4 + uvOffset);
        bufferBuilder.addVertex(matrix, size, y + size, -size).setUv(0, 0 + uvOffset);
        bufferBuilder.addVertex(matrix, size, y + size, size).setUv(4, 0 + uvOffset);
        bufferBuilder.addVertex(matrix, size, y - size, size).setUv(4, 4 + uvOffset);
        bufferBuilder.addVertex(matrix, -size, y - size, -size).setUv(4, 4 - uvOffset);
        bufferBuilder.addVertex(matrix, -size, y - size, size).setUv(0, 4 - uvOffset);
        bufferBuilder.addVertex(matrix, -size, y + size, size).setUv(0, 0 - uvOffset);
        bufferBuilder.addVertex(matrix, -size, y + size, -size).setUv(4, 0 - uvOffset);
        bufferBuilder.addVertex(matrix, -size, y + size, -size).setUv(0, 0);
        bufferBuilder.addVertex(matrix, -size, y + size, size).setUv(0, 8);
        bufferBuilder.addVertex(matrix, size, y + size, size).setUv(8, 8);
        bufferBuilder.addVertex(matrix, size, y + size, -size).setUv(8, 0);
        MeshData mesh = bufferBuilder.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static class AoeInstance {
        private final Vec3 start;
        private final Vec3 end;
        private final int type;
        private final float size;
        private final float size2;
        private final long startTime;
        private long endTime;
        private final int color;

        public AoeInstance(Vec3 start, Vec3 end, int type, float size, float size2, int duration, int color) {
            this.start = start;
            this.end = end;
            this.type = type;
            this.size = size;
            this.size2 = size2;
            this.startTime = Minecraft.getInstance().level.getGameTime();
            this.endTime = this.startTime + duration;
            this.color = color;
        }

        public void refresh(int duration) {
            this.endTime = Minecraft.getInstance().level.getGameTime() + duration;
        }

        public boolean render(PoseStack poseStack, BufferBuilder buffer, long gameTime, float partialTick) {
            float totalAge = (float) (gameTime - startTime) + partialTick;
            float remaining = (float) (endTime - gameTime) - partialTick;
            if (remaining < 0) return true;

            // Interpolate size for smooth growth (lerp from 0 to size in first 10 ticks)
            float growthDuration = 10.0f;
            float currentSize = totalAge < growthDuration ? Mth.lerp(totalAge / growthDuration, 0.0f, size) : size;

            float alphaMult = 1.0f;
            if (remaining < 5) {
                alphaMult = remaining / 5.0f;
            }

            int r = (color >> 16) & 0xFF;
            int g = (color >> 8) & 0xFF;
            int b = color & 0xFF;
            int a = (int) (((color >> 24) & 0xFF) * alphaMult);
            if (a == 0 && color != 0) a = (int) (100 * alphaMult); // Default alpha reduced to 100

            Matrix4f matrix = poseStack.last().pose();
            double yOff = 0.15;
            float pulse = (Mth.sin(totalAge * 0.2f) * 0.15f + 0.85f); // Pulse effect
            int alphaFill = (int) (a * 0.5f * pulse);
            int alphaBorder = a;

            if (type == 0) { // Line
                Vec3 dir = end.subtract(start).normalize();
                Vec3 currentEnd = totalAge < growthDuration ? start.add(end.subtract(start).scale(Mth.lerp(totalAge / growthDuration, 0.0, 1.0))) : end;
                Vec3 perp = new Vec3(-dir.z, 0, dir.x).scale(currentSize / 2.0);
                float borderW = 0.15f;
                Vec3 perpInner = perp.scale(Math.max(0, currentSize - borderW) / currentSize);

                // Main Fill
                renderQuad(matrix, buffer, start, currentEnd, perpInner, yOff, r, g, b, alphaFill);
                // Borders
                renderLine(matrix, buffer, start.add(perp), currentEnd.add(perp), borderW, yOff, r, g, b, alphaBorder);
                renderLine(matrix, buffer, start.subtract(perp), currentEnd.subtract(perp), borderW, yOff, r, g, b, alphaBorder);
            } else if (type == 1) { // Circle
                int segments = 64;
                float borderW = 0.3f;
                float innerR = Math.max(0, currentSize - borderW);
                
                for (int i = 0; i < segments; i++) {
                    double a1 = (i * 2.0 * Math.PI) / segments;
                    double a2 = ((i + 1) * 2.0 * Math.PI) / segments;

                    float s1 = (float)Math.sin(a1), c1 = (float)Math.cos(a1);
                    float s2 = (float)Math.sin(a2), c2 = (float)Math.cos(a2);

                    // Fill
                    buffer.addVertex(matrix, (float)start.x, (float)(start.y + yOff), (float)start.z).setColor(r, g, b, alphaFill);
                    buffer.addVertex(matrix, (float)(start.x + c1 * innerR), (float)(start.y + yOff), (float)(start.z + s1 * innerR)).setColor(r, g, b, alphaFill);
                    buffer.addVertex(matrix, (float)(start.x + c2 * innerR), (float)(start.y + yOff), (float)(start.z + s2 * innerR)).setColor(r, g, b, alphaFill);
                    buffer.addVertex(matrix, (float)start.x, (float)(start.y + yOff), (float)start.z).setColor(r, g, b, alphaFill);

                    // Border Ring
                    buffer.addVertex(matrix, (float)(start.x + c1 * innerR), (float)(start.y + yOff), (float)(start.z + s1 * innerR)).setColor(r, g, b, alphaBorder);
                    buffer.addVertex(matrix, (float)(start.x + c1 * currentSize), (float)(start.y + yOff), (float)(start.z + s1 * currentSize)).setColor(r, g, b, alphaBorder);
                    buffer.addVertex(matrix, (float)(start.x + c2 * currentSize), (float)(start.y + yOff), (float)(start.z + s2 * currentSize)).setColor(r, g, b, alphaBorder);
                    buffer.addVertex(matrix, (float)(start.x + c2 * innerR), (float)(start.y + yOff), (float)(start.z + s2 * innerR)).setColor(r, g, b, alphaBorder);
                }
            } else if (type == 2) { // Sector
                int segments = 48;
                double halfAngle = Math.toRadians(size2 / 2.0);
                double dirAngle = Math.atan2(end.z, end.x);
                float borderW = 0.3f;
                float innerR = Math.max(0, currentSize - borderW);

                for (int i = 0; i < segments; i++) {
                    double a1 = dirAngle - halfAngle + (halfAngle * 2.0 * i / segments);
                    double a2 = dirAngle - halfAngle + (halfAngle * 2.0 * (i + 1) / segments);

                    float s1 = (float)Math.sin(a1), c1 = (float)Math.cos(a1);
                    float s2 = (float)Math.sin(a2), c2 = (float)Math.cos(a2);

                    // Fill
                    buffer.addVertex(matrix, (float)start.x, (float)(start.y + yOff), (float)start.z).setColor(r, g, b, alphaFill);
                    buffer.addVertex(matrix, (float)(start.x + c1 * innerR), (float)(start.y + yOff), (float)(start.z + s1 * innerR)).setColor(r, g, b, alphaFill);
                    buffer.addVertex(matrix, (float)(start.x + c2 * innerR), (float)(start.y + yOff), (float)(start.z + s2 * innerR)).setColor(r, g, b, alphaFill);
                    buffer.addVertex(matrix, (float)start.x, (float)(start.y + yOff), (float)start.z).setColor(r, g, b, alphaFill);

                    // Border Arc
                    buffer.addVertex(matrix, (float)(start.x + c1 * innerR), (float)(start.y + yOff), (float)(start.z + s1 * innerR)).setColor(r, g, b, alphaBorder);
                    buffer.addVertex(matrix, (float)(start.x + c1 * currentSize), (float)(start.y + yOff), (float)(start.z + s1 * currentSize)).setColor(r, g, b, alphaBorder);
                    buffer.addVertex(matrix, (float)(start.x + c2 * currentSize), (float)(start.y + yOff), (float)(start.z + s2 * currentSize)).setColor(r, g, b, alphaBorder);
                    buffer.addVertex(matrix, (float)(start.x + c2 * innerR), (float)(start.y + yOff), (float)(start.z + s2 * innerR)).setColor(r, g, b, alphaBorder);
                }
            }
            return false;
        }

        private void renderQuad(Matrix4f matrix, BufferBuilder buffer, Vec3 s, Vec3 e, Vec3 perp, double y, int r, int g, int b, int a) {
            buffer.addVertex(matrix, (float) (s.x - perp.x), (float) (s.y + y), (float) (s.z - perp.z)).setColor(r, g, b, a);
            buffer.addVertex(matrix, (float) (s.x + perp.x), (float) (s.y + y), (float) (s.z + perp.z)).setColor(r, g, b, a);
            buffer.addVertex(matrix, (float) (e.x + perp.x), (float) (e.y + y), (float) (e.z + perp.z)).setColor(r, g, b, a);
            buffer.addVertex(matrix, (float) (e.x - perp.x), (float) (e.y + y), (float) (e.z - perp.z)).setColor(r, g, b, a);
        }

        private void renderLine(Matrix4f matrix, BufferBuilder buffer, Vec3 s, Vec3 e, float w, double y, int r, int g, int b, int a) {
            Vec3 dir = e.subtract(s).normalize();
            Vec3 perp = new Vec3(-dir.z, 0, dir.x).scale(w / 2.0);
            renderQuad(matrix, buffer, s, e, perp, y, r, g, b, a);
        }
    }
}
