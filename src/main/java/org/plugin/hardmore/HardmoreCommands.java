package org.plugin.hardmore;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.plugin.hardmore.entities.goals.SkillHandler;

import java.util.Collection;

@EventBusSubscriber(modid = Hardmore.MODID)
public class HardmoreCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("hardmore")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("levelcap")
                        .then(Commands.argument("value", IntegerArgumentType.integer(1))
                                .executes(context -> {
                                    int value = IntegerArgumentType.getInteger(context, "value");
                                    Config.bossLevelCap = value;
                                    Config.save();
                                    context.getSource().sendSuccess(() -> Component.literal("Level cap set to: " + value), true);
                                    return 1;
                                })
                        )
                )
                .then(Commands.literal("bossify")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("level", IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                            Collection<? extends Entity> entities = EntityArgument.getEntities(context, "targets");
                                            int level = IntegerArgumentType.getInteger(context, "level");
                                            ServerLevel world = context.getSource().getLevel();
                                            int count = 0;
                                            for (Entity entity : entities) {
                                                if (entity instanceof Mob mob) {
                                                    EntityPatchHandler.resetBoss(mob);
                                                    EntityPatchHandler.setupBoss(mob, world, level);
                                                    count++;
                                                }
                                            }
                                            int finalCount = count;
                                            context.getSource().sendSuccess(() -> Component.literal("Successfully bossified " + finalCount + " mobs with level " + level), true);
                                            return count;
                                        })
                                )
                        )
                )
                .then(Commands.literal("mobskill")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("skill", StringArgumentType.string())
                                        .executes(context -> {
                                            Collection<? extends Entity> entities = EntityArgument.getEntities(context, "targets");
                                            String skillName = StringArgumentType.getString(context, "skill");
                                            int count = 0;
                                            for (Entity entity : entities) {
                                                if (entity instanceof Mob mob) {
                                                    boolean success = false;
                                                    for (WrappedGoal wrappedGoal : mob.goalSelector.getAvailableGoals()) {
                                                        if (wrappedGoal.getGoal() instanceof SkillHandler handler) {
                                                            if (handler.forceSkill(skillName)) {
                                                                success = true;
                                                                break;
                                                            }
                                                        }
                                                    }
                                                    if (success) count++;
                                                }
                                            }
                                            int finalCount = count;
                                            context.getSource().sendSuccess(() -> Component.literal("Forced skill '" + skillName + "' on " + finalCount + " mobs"), true);
                                            return count;
                                        })
                                )
                        )
                )
        );
    }
}
