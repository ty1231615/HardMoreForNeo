package org.plugin.hardmore.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.items.GunItem;
import org.plugin.hardmore.items.sniper.SniperItem;
import org.plugin.hardmore.network.ReloadPacket;
import org.plugin.hardmore.network.packet.PlayerActionPacket;
import org.plugin.hardmore.player.SwordAction;

@EventBusSubscriber(modid = Hardmore.MODID, value = Dist.CLIENT)
public class ClientEventHandler {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        while (ClientModEvents.RELOAD_KEY.consumeClick()) {
            if (mc.player.getMainHandItem().getItem() instanceof GunItem || 
                mc.player.getOffhandItem().getItem() instanceof GunItem) {
                PacketDistributor.sendToServer(new ReloadPacket());
            }
        }

        // Sharpening Key (Dedicated)
        if (ClientModEvents.SHARPEN_KEY.isDown()) {
            if (mc.player.tickCount % 5 == 0) {
                PacketDistributor.sendToServer(new PlayerActionPacket(SwordAction.SHARPEN.getId()));
            }
        }

        // Handle Action Key and Right Click for Skills
        boolean actionPressed = ClientModEvents.ACTION_KEY.consumeClick();
        
        // Only consume right-click if holding a sword to avoid breaking normal interactions
        boolean holdingSword = mc.player.getMainHandItem().getItem() instanceof SwordItem;
        boolean usePressed = holdingSword && mc.options.keyUse.consumeClick();

        if (actionPressed || usePressed) {
            SwordAction action;
            if (mc.player.isShiftKeyDown()) {
                action = SwordAction.PARRY;
            } else if (usePressed) {
                // Right click explicitly acts as TATEGIRI (Base Attack / Derivation Key)
                action = SwordAction.TATEGIRI;
            } else if (!mc.player.onGround()) {
                action = SwordAction.KIRIAGE;
            } else if (mc.player.isSprinting()) {
                action = SwordAction.YOKOGIRI;
            } else {
                action = SwordAction.TATEGIRI;
            }
            PacketDistributor.sendToServer(new PlayerActionPacket(action.getId()));
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        ItemStack stack = player.getUseItem();
        if (!stack.isEmpty() && stack.getItem() instanceof SniperItem) {
            int useDuration = player.getTicksUsingItem();
            // 構えている時間に応じてズームを深くする（スパイグラスのような挙動）
            float fovScale = 0.1F; // 最大ズーム倍率の逆数的なもの
            float progress = Math.min(useDuration / 20F, 1.0F); // 1秒で最大ズーム
            
            double currentFov = event.getFOV();
            double targetFov = currentFov * (1.0F - (0.8F * progress)); // 最大で元のFOVの20%にする
            
            event.setFOV(targetFov);
        }
    }
}
