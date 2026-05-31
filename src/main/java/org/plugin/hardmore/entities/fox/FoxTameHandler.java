package org.plugin.hardmore.entities.fox;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.mixins.FoxAccessor;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.utility.TeamManager;

import java.util.Set;
import java.util.UUID;

/**
 * FoxTameHandler: キツネのテイムとAI管理 (Converted to Goal)
 */
@EventBusSubscriber(modid = Hardmore.MODID)
public class FoxTameHandler {

    private static final Set<net.minecraft.world.item.Item> RAW_MEATS = Set.of(
            Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT
    );

    private static final String[] LEAVE_MESSAGES = {
            "キツネは去っていった",
            "キツネは一度だけ振り返り、森の奥へと消えていった",
            "キツネは自由を求めて旅立った",
            "その旅がいつか群星にたどり着かんことを",
            "クンクンと鼻を鳴らし、キツネは新しい冒険へ向かった",
            "キツネは少し寂しそうに去っていった",
            "長い間ありがとう。キツネは静かに立ち去った",
            "キツネは尻尾をひと振りして、地平線の彼方へ消えた",
            "キツネはもう、あなたの後を追うことはない",
            "彼は野生の呼び声に応え、去っていった",
            "キツネはあなたの優しさを胸に、未知の地へと向かった",
            "またどこかで会おう。キツネは風のように消え去った",
            "彼は最後に小さく鳴き、姿を消した",
            "キツネは雪の降る方へと、足跡を残さず消えていった",
            "あなたとの思い出を宝物に、キツネは旅を続けた",
            "キツネは満足げな表情で、住み慣れた土地を後にした",
            "彼はもはやペットではなく、一匹の誇り高き野生のキツネだ",
            "キツネは夕日に向かって、真っ直ぐに駆け抜けていった",
            "さようなら、小さな友。キツネは物語の向こう側へ消えた",
            "彼は新たな目標を見つけたようだ",
    };

    @SubscribeEvent
    public static void onFoxInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Fox fox)) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();

        if (fox.getPersistentData().getBoolean("hardmore:is_reinforcement")) {
            if (RAW_MEATS.contains(stack.getItem())) {
                player.displayClientMessage(Component.literal("このキツネをテイムすることはできません"), true);
            }
            return;
        }

        if (RAW_MEATS.contains(stack.getItem())) {
            if (!fox.level().isClientSide) {
                boolean isTamed = fox.getPersistentData().getBoolean("hardmore:is_tamed");

                if (!isTamed) {
                    if (fox.getRandom().nextInt(3) == 0) {
                        fox.getPersistentData().putBoolean("hardmore:is_tamed", true);
                        fox.getPersistentData().putUUID("hardmore:owner_uuid", player.getUUID());
                        ((org.plugin.hardmore.mixins.FoxAccessor) fox).invokeAddTrustedUUID(player.getUUID());
                        fox.setInvulnerable(true);
                        fox.setPersistenceRequired();
                        TeamManager.joinPlayerTeam(fox, player);
                        showParticles(fox, true);
                        setupFoxAI(fox);
                        player.displayClientMessage(Component.literal("キツネをテイムしました！"), true);
                    } else {
                        showParticles(fox, false);
                    }
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                } else {
                    if (fox.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                        UUID ownerUuid = fox.getPersistentData().getUUID("hardmore:owner_uuid");
                        if (player.getUUID().equals(ownerUuid)) {
                            fox.setPersistenceRequired();
                            fox.setInvulnerable(true);
                            
                            if (fox.getHealth() < fox.getMaxHealth()) {
                                fox.heal(3.0F);
                                showParticles(fox, true);
                                fox.setIsPouncing(true);
                                if (!player.getAbilities().instabuild) {
                                    stack.shrink(1);
                                }
                            }
                        }
                    }
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(fox.level().isClientSide));
        } else if (stack.is(Items.STICK) && fox.getPersistentData().getBoolean("hardmore:is_tamed")) {
            if (!fox.level().isClientSide && fox.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                UUID ownerUuid = fox.getPersistentData().getUUID("hardmore:owner_uuid");
                if (player.getUUID().equals(ownerUuid)) {
                    fox.setPersistenceRequired();
                    float currentRange = fox.getPersistentData().getFloat("hardmore:action_range");
                    if (currentRange <= 0) currentRange = 6.0F;

                    if (player.isShiftKeyDown()) {
                        currentRange = Math.max(2.0F, currentRange - 1.0F);
                    } else {
                        currentRange = Math.min(50.0F, currentRange + 1.0F);
                    }

                    fox.getPersistentData().putFloat("hardmore:action_range", currentRange);
                    player.displayClientMessage(Component.literal("キツネの行動範囲を " + currentRange + " に設定しました"), true);
                    showParticles(fox, true);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(fox.level().isClientSide));
        } else if (stack.is(Items.PAPER) && fox.getPersistentData().getBoolean("hardmore:is_tamed")) {
            if (!fox.level().isClientSide && fox.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                UUID ownerUuid = fox.getPersistentData().getUUID("hardmore:owner_uuid");
                if (player.getUUID().equals(ownerUuid)) {
                    fox.getPersistentData().putUUID("hardmore:last_owner_uuid", ownerUuid);
                    fox.getPersistentData().putBoolean("hardmore:is_tamed", false);
                    fox.getPersistentData().remove("hardmore:owner_uuid");
                    fox.getPersistentData().remove("hardmore:is_ordered_to_sit");
                    fox.setInvulnerable(false);
                    fox.setSitting(false);
                    TeamManager.leavePlayerTeam(fox, player);
                    
                    double angle = fox.getRandom().nextDouble() * Math.PI * 2;
                    double distance = 500 + fox.getRandom().nextDouble() * 1000;
                    double targetX = fox.getX() + Math.cos(angle) * distance;
                    double targetZ = fox.getZ() + Math.sin(angle) * distance;
                    
                    fox.getPersistentData().putBoolean("hardmore:is_leaving", true);
                    fox.getPersistentData().putDouble("hardmore:leave_x", targetX);
                    fox.getPersistentData().putDouble("hardmore:leave_z", targetZ);
                    
                    setupFoxAI(fox);
                    
                    String randomMessage = LEAVE_MESSAGES[fox.getRandom().nextInt(LEAVE_MESSAGES.length)];
                    player.displayClientMessage(Component.literal(randomMessage), false);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(fox.level().isClientSide));
        } else if (player.isShiftKeyDown() && fox.getPersistentData().getBoolean("hardmore:is_tamed")) {
            if (!fox.level().isClientSide && fox.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                UUID ownerUuid = fox.getPersistentData().getUUID("hardmore:owner_uuid");
                if (player.getUUID().equals(ownerUuid)) {
                    ItemStack foxItem = fox.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                    if (stack.isEmpty()) {
                        if (!foxItem.isEmpty()) {
                            if (player.getInventory().add(foxItem.copy())) {
                                fox.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                                fox.getPersistentData().putBoolean("hardmore:manual_item", false);
                                fox.setCanPickUpLoot(true);
                                player.displayClientMessage(Component.literal("キツネからアイテムを受け取りました"), true);
                            } else {
                                player.displayClientMessage(Component.literal("インベントリがいっぱいです"), true);
                            }
                        }
                    } else {
                        if (foxItem.isEmpty()) {
                            ItemStack toGive = stack.split(1);
                            fox.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, toGive);
                            fox.getPersistentData().putBoolean("hardmore:manual_item", true);
                            fox.setCanPickUpLoot(false);
                            player.displayClientMessage(Component.literal("キツネにアイテムを持たせました"), true);
                        } else {
                            player.displayClientMessage(Component.literal("キツネはすでにアイテムを持っています"), true);
                        }
                    }
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(fox.level().isClientSide));
        } else if (fox.getPersistentData().getBoolean("hardmore:is_tamed")) {
            if (!fox.level().isClientSide && fox.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                UUID ownerUuid = fox.getPersistentData().getUUID("hardmore:owner_uuid");
                if (player.getUUID().equals(ownerUuid)) {
                    boolean isSitting = !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit");
                    fox.getPersistentData().putBoolean("hardmore:is_ordered_to_sit", isSitting);
                    fox.setSitting(isSitting);
                    fox.getNavigation().stop();
                    
                    String msg = isSitting ? "キツネを待機させました" : "キツネを立たせました";
                    player.displayClientMessage(Component.literal(msg), true);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(fox.level().isClientSide));
        }
    }

    @SubscribeEvent
    public static void onFoxTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Fox fox) {
            int giftCd = fox.getPersistentData().getInt("hardmore:gift_cooldown");
            if (giftCd > 0) fox.getPersistentData().putInt("hardmore:gift_cooldown", giftCd - 1);
            
            int pounceCd = fox.getPersistentData().getInt("hardmore:pounce_cooldown");
            if (pounceCd > 0) fox.getPersistentData().putInt("hardmore:pounce_cooldown", pounceCd - 1);

            int jumpCd = fox.getPersistentData().getInt("hardmore:happy_jump_cd");
            if (jumpCd > 0) fox.getPersistentData().putInt("hardmore:happy_jump_cd", jumpCd - 1);

            int lookJumpCd = fox.getPersistentData().getInt("hardmore:look_jump_cd");
            if (lookJumpCd > 0) fox.getPersistentData().putInt("hardmore:look_jump_cd", lookJumpCd - 1);

            int reinforcementCd = fox.getPersistentData().getInt("hardmore:reinforcement_cooldown");
            if (reinforcementCd > 0) fox.getPersistentData().putInt("hardmore:reinforcement_cooldown", reinforcementCd - 1);

            int combatPounceCd = fox.getPersistentData().getInt("hardmore:combat_pounce_cd");
            if (combatPounceCd > 0) fox.getPersistentData().putInt("hardmore:combat_pounce_cd", combatPounceCd - 1);

            if (fox.getPersistentData().getBoolean("hardmore:is_reinforcement")) {
                int timer = fox.getPersistentData().getInt("hardmore:reinforcement_timer");
                if (timer > 0) {
                    fox.getPersistentData().putInt("hardmore:reinforcement_timer", timer - 1);
                } else {
                    if (fox.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.POOF, fox.getX(), fox.getY() + 0.5, fox.getZ(), 5, 0.2, 0.2, 0.2, 0.0);
                    }
                    fox.discard();
                    return;
                }
            }

            int noPickup = fox.getPersistentData().getInt("hardmore:no_pickup_timer");
            if (noPickup > 0) {
                fox.getPersistentData().putInt("hardmore:no_pickup_timer", noPickup - 1);
                if (noPickup == 1) {
                    fox.setCanPickUpLoot(true);
                }
            }

            if (fox.getPersistentData().getBoolean("hardmore:is_tamed") && !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) {
                if (fox.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                    UUID uuid = fox.getPersistentData().getUUID("hardmore:owner_uuid");
                    Player owner = fox.level().getPlayerByUUID(uuid);
                    if (owner != null) {
                        handleCalling(fox, owner);

                        float range = fox.getPersistentData().getFloat("hardmore:action_range");
                        if (range <= 0) range = 15.0F;
                        double resetDistSqr = Math.max(100.0D, (double)((range + 4.0F) * (range + 4.0F)));
                        
                        if (fox.distanceToSqr(owner) > resetDistSqr) {
                            if (fox.isSitting() || fox.isSleeping()) {
                                FoxAccessor accessor = (FoxAccessor) fox;
                                accessor.invokeSetSitting(false);
                                accessor.invokeSetSleeping(false);
                            }
                        }
                    }
                }
            } else if (fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) {
                if (!fox.isSitting()) {
                    fox.setSitting(true);
                }
                fox.getNavigation().stop();
                
                if (fox.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                    UUID uuid = fox.getPersistentData().getUUID("hardmore:owner_uuid");
                    Player owner = fox.level().getPlayerByUUID(uuid);
                    if (owner != null) {
                        handleCalling(fox, owner);
                    }
                }
            }

            if (fox.getPersistentData().getBoolean("hardmore:is_leaving")) {
                boolean playerNearby = fox.level().hasNearbyAlivePlayer(fox.getX(), fox.getY(), fox.getZ(), 100.0);
                if (!playerNearby) {
                    double tx = fox.getPersistentData().getDouble("hardmore:leave_x");
                    double tz = fox.getPersistentData().getDouble("hardmore:leave_z");
                    double ty = fox.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int)tx, (int)tz) + 1;
                    
                    fox.teleportTo(tx, ty, tz);
                    fox.getPersistentData().remove("hardmore:is_leaving");
                    fox.getPersistentData().remove("hardmore:leave_x");
                    fox.getPersistentData().remove("hardmore:leave_z");
                    setupFoxAI(fox);
                }
            }
        }
    }

    private static void handleCalling(Fox fox, Player player) {
        if (player.isShiftKeyDown() && fox.distanceToSqr(player) > 25.0) {
            Vec3 lookDir = player.getViewVector(1.0F).normalize();
            Vec3 toFox = fox.position().add(0, fox.getBbHeight() / 2, 0).subtract(player.getEyePosition()).normalize();
            double dot = lookDir.dot(toFox);

            if (dot > 0.985) {
                int callTimer = fox.getPersistentData().getInt("hardmore:call_timer") + 1;
                fox.getPersistentData().putInt("hardmore:call_timer", callTimer);

                fox.getLookControl().setLookAt(player, 30.0F, 30.0F);

                if (callTimer >= 40) {
                    fox.getPersistentData().putInt("hardmore:call_timer", 0);
                    fox.getPersistentData().putBoolean("hardmore:is_ordered_to_sit", false);
                    fox.setSitting(false);
                    fox.getNavigation().moveTo(player, 1.2D);
                    showParticles(fox, true);
                } else if (callTimer == 1) {
                    if (fox.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.NOTE, fox.getX(), fox.getY() + fox.getBbHeight() + 0.2, fox.getZ(), 1, 0, 0, 0, 0);
                    }
                }
            } else {
                fox.getPersistentData().putInt("hardmore:call_timer", 0);
            }
        } else {
            fox.getPersistentData().putInt("hardmore:call_timer", 0);
        }
    }

    @SubscribeEvent
    public static void onFoxJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;

        if (event.getEntity() instanceof Fox fox) {
            setupFoxAI(fox);
            if (fox.getPersistentData().getBoolean("hardmore:is_tamed")) {
                fox.setInvulnerable(true);
                fox.setPersistenceRequired();
            }
        } else if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity itemEntity) {
            if (itemEntity.getOwner() instanceof Player) {
                itemEntity.getPersistentData().putBoolean("hardmore:player_dropped", true);
            }
        }
    }

    private static void setupFoxAI(Fox fox) {
        boolean isTamed = fox.getPersistentData().getBoolean("hardmore:is_tamed");
        boolean isLeaving = fox.getPersistentData().getBoolean("hardmore:is_leaving");
        boolean isReinforcement = fox.getPersistentData().getBoolean("hardmore:is_reinforcement");

        fox.goalSelector.getAvailableGoals().removeIf(wrappedGoal -> {
            var goal = wrappedGoal.getGoal();
            String className = goal.getClass().getSimpleName();
            return goal instanceof net.minecraft.world.entity.ai.goal.AvoidEntityGoal || 
                   className.equals("SeekShelterGoal") ||
                   className.contains("FoxSearchForItemsGoal") ||
                   className.contains("Behavior");
        });
        
        fox.goalSelector.addGoal(9, new FoxSearchForItemsFilterBehavior<>(fox));
        
        if (isReinforcement) {
            fox.goalSelector.getAvailableGoals().removeIf(wrappedGoal -> {
                var goal = wrappedGoal.getGoal();
                return !(goal instanceof net.minecraft.world.entity.ai.goal.FloatGoal ||
                         goal instanceof net.minecraft.world.entity.ai.goal.LookAtPlayerGoal);
            });
            fox.goalSelector.addGoal(1, new FoxReinforcementDispersalBehavior<>(fox));
            fox.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(fox, 1.3D, true));
            return;
        }

        if (isLeaving) {
            fox.goalSelector.addGoal(0, new FoxLeaveBehavior<>(fox, 1.0D));
            return;
        }

        fox.goalSelector.getAvailableGoals().removeIf(wrappedGoal -> 
                wrappedGoal.getGoal() instanceof net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
        );

        if (!isTamed) {
            fox.goalSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(fox, Wolf.class, 8.0F, 1.6D, 1.4D, net.minecraft.world.entity.EntitySelector.NO_CREATIVE_OR_SPECTATOR::test));
            fox.goalSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(fox, PolarBear.class, 8.0F, 1.6D, 1.4D, net.minecraft.world.entity.EntitySelector.NO_CREATIVE_OR_SPECTATOR::test));
            fox.goalSelector.addGoal(7, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(fox, 1.0D));
            fox.goalSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(fox, Player.class, 16.0F, 1.6D, 1.4D, (living) -> {
                if (!(living instanceof Player p)) return false;
                return !p.isCreative() && !p.isSpectator() && !p.isCrouching();
            }));
        } else {
            fox.targetSelector.addGoal(1, new FoxTargetOwnerAttackerBehavior<>(fox));
            fox.targetSelector.addGoal(2, new FoxTargetOwnerTargetBehavior<>(fox));
            
            fox.targetSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(fox, net.minecraft.world.entity.monster.Monster.class, 5, true, false, (living) -> {
                return fox.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).getItem() instanceof org.plugin.hardmore.items.GunItem;
            }) {
                @Override
                protected double getFollowDistance() {
                    double base = super.getFollowDistance();
                    if (fox.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).getItem() instanceof org.plugin.hardmore.items.sniper.SniperItem) {
                        return Math.max(base, 48.0D);
                    }
                    return base;
                }
            });
            
            fox.goalSelector.addGoal(7, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(fox, 1.0D) {
                @Override
                public boolean canUse() {
                    return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && super.canUse();
                }
            });
            addTameGoals(fox);
        }
    }

    private static void addTameGoals(Fox fox) {
        boolean alreadyHasGoal = fox.goalSelector.getAvailableGoals().stream()
                .anyMatch(g -> g.getGoal() instanceof FoxFollowOwnerBehavior);

        if (!alreadyHasGoal) {
            fox.goalSelector.addGoal(1, new FoxHappyJumpBehavior<>(fox) {
                @Override public boolean canUse() { return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && super.canUse(); }
            });
            fox.goalSelector.addGoal(1, new FoxLookAtOwnerJumpBehavior<>(fox) {
                @Override public boolean canUse() { return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && super.canUse(); }
            });
            fox.goalSelector.addGoal(1, new FoxGiftDeliveryBehavior<>(fox));
            fox.goalSelector.addGoal(1, new FoxReinforcementBehavior<>(fox));

            fox.goalSelector.addGoal(2, new FoxGunAttackBehavior<>(fox));
            fox.goalSelector.addGoal(2, new FoxCombatPounceBehavior<>(fox));
            fox.goalSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(fox, 1.2D, true) {
                @Override
                public boolean canUse() {
                    return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") &&
                           !(fox.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).getItem() instanceof org.plugin.hardmore.items.GunItem) && 
                           super.canUse();
                }
            });

            fox.goalSelector.addGoal(4, new FoxFollowOwnerBehavior<>(fox, 1.2D, 15.0F, 2.0F));

            fox.goalSelector.addGoal(5, new FoxSleepOnBedBehavior<>(fox, 1.0D, 8) {
                @Override public boolean canUse() { return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && super.canUse(); }
            });
            fox.goalSelector.addGoal(6, new FoxRandomIdleBehavior<>(fox) {
                @Override public boolean canUse() { return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && super.canUse(); }
            });
            fox.goalSelector.addGoal(6, new FoxTailChaseBehavior<>(fox) {
                @Override public boolean canUse() { return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && super.canUse(); }
            });
            fox.goalSelector.addGoal(7, new FoxSniffSearchBehavior<>(fox) {
                @Override public boolean canUse() { return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && super.canUse(); }
            });
            fox.goalSelector.addGoal(7, new FoxIdlePounceBehavior<>(fox) {
                @Override public boolean canUse() { return !fox.getPersistentData().getBoolean("hardmore:is_ordered_to_sit") && super.canUse(); }
            });
        }
    }

    private static void showParticles(Fox fox, boolean success) {
        if (fox.level() instanceof ServerLevel serverLevel) {
            for (int i = 0; i < 7; ++i) {
                double d0 = fox.getRandom().nextGaussian() * 0.02D;
                double d1 = fox.getRandom().nextGaussian() * 0.02D;
                double d2 = fox.getRandom().nextGaussian() * 0.02D;
                serverLevel.sendParticles(
                        success ? ParticleTypes.HEART : ParticleTypes.SMOKE,
                        fox.getRandomX(1.0D),
                        fox.getRandomY() + 0.5D,
                        fox.getRandomZ(1.0D),
                        1, d0, d1, d2, 0.0D
                );
            }
        }
    }
}
