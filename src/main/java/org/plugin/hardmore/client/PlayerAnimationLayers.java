package org.plugin.hardmore.client;

import dev.kosmx.playerAnim.api.layered.AnimationStack;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.player.AbstractClientPlayer;
import java.util.WeakHashMap;

public class PlayerAnimationLayers {
    private static final WeakHashMap<AbstractClientPlayer, ModifierLayer<IAnimation>> layers = new WeakHashMap<>();

    public static ModifierLayer<IAnimation> getOrCreateLayer(AbstractClientPlayer player) {
        return layers.computeIfAbsent(player, p -> {
            ModifierLayer<IAnimation> layer = new ModifierLayer<>();
            AnimationStack stack = PlayerAnimationAccess.getPlayerAnimLayer(p);
            if (stack != null) {
                stack.addAnimLayer(1000, layer);
            }
            return layer;
        });
    }
}
