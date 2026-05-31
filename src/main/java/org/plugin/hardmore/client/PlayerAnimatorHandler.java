package org.plugin.hardmore.client;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.plugin.hardmore.Hardmore;

public class PlayerAnimatorHandler {
    public static void playAnimation(AbstractClientPlayer player, String animName) {
        if (animName.equals("stop")) {
            ModifierLayer<IAnimation> layer = PlayerAnimationLayers.getOrCreateLayer(player);
            if (layer != null) {
                layer.setAnimation(null);
            }
            return;
        }
        String fullAnimName = animName;
        // マッピングが必要な場合のみプレフィックスを付与
        if (animName.equals("tategiri") || animName.equals("yokogiri") || animName.equals("backslash") || animName.equals("kiriage")) {
            fullAnimName = "animation.attack.sword." + animName;
        }

        var animationEntry = PlayerAnimationRegistry.getAnimation(ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, fullAnimName));
        
        if (animationEntry instanceof KeyframeAnimation animation) {
            ModifierLayer<IAnimation> layer = PlayerAnimationLayers.getOrCreateLayer(player);
            if (layer != null) {
                // 特殊な保持ロジックなしで、そのまま再生
                layer.setAnimation(new KeyframeAnimationPlayer(animation));
            }
        }
    }

    public static void clientTick(AbstractClientPlayer player) {
        // 特別な後処理が必要なくなったため、空にするか削除可能です
    }
}
