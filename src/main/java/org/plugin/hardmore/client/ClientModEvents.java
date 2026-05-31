package org.plugin.hardmore.client;

import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.ShulkerBulletRenderer;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.custom.bob.BobEntityRenderer;
import org.plugin.hardmore.entities.custom.BeamTurretEntityRenderer;
import org.plugin.hardmore.entities.custom.wither.AstralWitherEntityRenderer;
import org.plugin.hardmore.entities.projectiles.BeamEntityRenderer;
import org.plugin.hardmore.entities.projectiles.bullet.BulletProjectileRenderer;
import org.plugin.hardmore.entities.projectiles.crystal.CrystalProjectileRenderer;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Hardmore.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    public static final KeyMapping RELOAD_KEY = new KeyMapping(
            "key.hardmore.reload", // キー設定画面での表示名（翻訳キー）
            GLFW.GLFW_KEY_R,       // デフォルト의 キー（R）
            "key.categories.hardmore" // キーのカテゴリ
    );

    public static final KeyMapping ACTION_KEY = new KeyMapping(
            "key.hardmore.action",
            GLFW.GLFW_KEY_N,
            "key.categories.hardmore"
    );

    public static final KeyMapping SHARPEN_KEY = new KeyMapping(
            "key.hardmore.sharpen",
            GLFW.GLFW_KEY_V,
            "key.categories.hardmore"
    );

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // PlayerAnimatorのレイヤーは PlayerAnimationLayers で動的に管理するため、ここでの登録は不要になりました
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // HEALING_ORB と CRYSTAL_PROJECTILE はそれぞれの型に合ったレンダラーを登録
        event.registerEntityRenderer(ModEntities.HEALING_ORB.get(), EndCrystalRenderer::new);
        event.registerEntityRenderer(ModEntities.CRYSTAL_PROJECTILE.get(), CrystalProjectileRenderer::new);
        
        // グレネードと追尾弾
        event.registerEntityRenderer(ModEntities.HARD_SHULKER_BULLET.get(), ShulkerBulletRenderer::new);
        event.registerEntityRenderer(ModEntities.GRENADE.get(), GrenadeRenderer::new);
        event.registerEntityRenderer(ModEntities.HOMING_BULLET.get(), ShulkerBulletRenderer::new);
        event.registerEntityRenderer(ModEntities.MISSILE.get(), ShulkerBulletRenderer::new);
        
        // カスタムレンダラー
        event.registerEntityRenderer(ModEntities.BEAM.get(), BeamEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.BEAM_TURRET.get(), BeamTurretEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.Bob.get(), BobEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.ASTRAL_WITHER.get(), AstralWitherEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.BULLET_PROJECTILE.get(), BulletProjectileRenderer::new);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(RELOAD_KEY);
        event.register(ACTION_KEY);
        event.register(SHARPEN_KEY);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "combo_hud"), ClientVisualEffectHandler::renderComboHUD);
    }

    public static void handleScreenShake(float intensity, int duration) {
        ClientVisualEffectHandler.setScreenShake(intensity, duration);
    }
}
