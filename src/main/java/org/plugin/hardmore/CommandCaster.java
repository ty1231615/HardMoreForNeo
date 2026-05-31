package org.plugin.hardmore;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;

@EventBusSubscriber(modid = Hardmore.MODID)
public class CommandCaster {
    // コマンド登録は Hardmore.java に統合されました
    
    @SubscribeEvent
    public static void RequestCommand(ServerChatEvent event) {
        if (event.getMessage().getString().equals("bob!")) {
            System.out.println("YEAH");
        }
    }
}
