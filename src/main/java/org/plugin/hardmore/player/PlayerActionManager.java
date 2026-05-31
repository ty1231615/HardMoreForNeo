package org.plugin.hardmore.player;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.network.packet.ComboSyncPacket;

import java.util.*;

@EventBusSubscriber(modid = Hardmore.MODID)
public class PlayerActionManager {
    private static final Map<UUID, AbstractActionTask> ACTIVE_TASKS = new HashMap<>();

    public static void handleActionRequest(ServerPlayer player, int actionId) {
        // 撃破状態中は技を使用不可にする
        if (player.hasEffect(org.plugin.hardmore.effects.ModEffects.defeated)) {
            return;
        }

        AbstractActionTask currentTask = ACTIVE_TASKS.get(player.getUUID());
        SwordAction action = SwordAction.fromId(actionId);

        if (currentTask != null) {
            // 1. Try chain attack (Additional attack ONLY during active phase)
            if (currentTask.active) {
                AbstractActionTask chainTask = currentTask.tryChainAttack(actionId);
                if (chainTask != null) {
                    startNewTask(player, currentTask, chainTask);
                    return;
                }
            }

            // 2. Try derivation if window is open
            if (currentTask.isInDerivationWindow()) {
                AbstractActionTask nextTask = currentTask.tryDerive(actionId);
                if (nextTask != null) {
                    startNewTask(player, currentTask, nextTask);
                    return;
                }
            }
        }

        // 3. Try starting a new action if no task is running or it is finished
        if (currentTask == null || currentTask.isFinished()) {
            AbstractActionTask newTask = createInitialTask(player, action);

            if (newTask != null && newTask.canStart()) {
                newTask.setComboCount(0);
                ACTIVE_TASKS.put(player.getUUID(), newTask);
                newTask.start();
                syncCombo(player, 0, newTask.getComboDamageBonus());
            }
        }
    }

    private static void startNewTask(ServerPlayer player, AbstractActionTask oldTask, AbstractActionTask newTask) {
        newTask.setComboCount(oldTask.getComboCount() + 1);
        ACTIVE_TASKS.put(player.getUUID(), newTask);
        newTask.start();
        syncCombo(player, newTask.getComboCount(), newTask.getComboDamageBonus());
    }

    private static AbstractActionTask createInitialTask(ServerPlayer player, SwordAction action) {
        if (action == null) return null;
        return switch (action) {
            case PARRY -> new ParryTask(player);
            case KIRIAGE -> new KiriageTask(player);
            case YOKOGIRI -> new YokogiriTask(player);
            case TATEGIRI -> new TategiriTask(player);
            case RUSH -> new RushTask(player);
            case SHARPEN -> {
                // Sharpen logic is handled by PolishingArtHandler via persistent data.
                // We signal it by setting the grace timer.
                player.getPersistentData().putInt("hardmore_polish_grace", 20);
                yield null; // No dedicated task needed for now as it's a passive-style hold.
            }
        };
    }

    private static void syncCombo(ServerPlayer player, int count, float bonus) {
        PacketDistributor.sendToPlayer(player, new ComboSyncPacket(count, bonus));
    }

    public static AbstractActionTask getActiveTask(ServerPlayer player) {
        return ACTIVE_TASKS.get(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<Map.Entry<UUID, AbstractActionTask>> it = ACTIVE_TASKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, AbstractActionTask> entry = it.next();
            AbstractActionTask task = entry.getValue();
            
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                it.remove();
                continue;
            }

            task.tick();
            updateActionBar(player, task);

            if (task.isFinished()) {
                it.remove();
                player.displayClientMessage(net.minecraft.network.chat.Component.empty(), true);
                syncCombo(player, 0, 0); // Reset UI
            }
        }
    }

    private static void updateActionBar(ServerPlayer player, AbstractActionTask task) {
        String message = task.getActionBarMessage();
        if (message != null && !message.isEmpty()) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(message), true);
        }
    }

    public interface IPlayerTask {
        void start();
        void tick();
        boolean isFinished();
        boolean canStart();
    }
}
