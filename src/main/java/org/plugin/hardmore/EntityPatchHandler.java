package org.plugin.hardmore;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.effects.ModEffects;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.bossEntity.goal.RandomTargetBehavior;
import org.plugin.hardmore.entities.custom.wither.HealingEndCrystal;
import org.plugin.hardmore.entities.custom.wither.goal.skill.*;
import org.plugin.hardmore.entities.goals.*;
import org.plugin.hardmore.entities.goals.ProjectileShot.ProjectileShot;
import org.plugin.hardmore.entities.goals.SpeedBoost.SpeedBoost;
import org.plugin.hardmore.entities.goals.Teleport.TeleportAction;
import org.plugin.hardmore.entities.goals.otherDelta.MobEffectDelta;
import org.plugin.hardmore.entities.goals.otherDelta.SimpleParticleDelta;
import org.plugin.hardmore.entities.goals.simpleAction.Teleport;
import org.plugin.hardmore.entities.goals.simpleGoal.AddMobEffectSkill;
import org.plugin.hardmore.entities.goals.simpleGoal.MobEffectModifierByHealthDelta;
import org.plugin.hardmore.entities.goals.simpleGoal.UseGunBehavior;
import org.plugin.hardmore.entities.goals.skills.ArrowRain.ArrowRain;
import org.plugin.hardmore.entities.goals.skills.ArrowRain.ArrowRainDelta;
import org.plugin.hardmore.entities.goals.skills.FromTheShadow.FromTheShadow;
import org.plugin.hardmore.entities.goals.skills.dragon.*;
import org.plugin.hardmore.entities.goals.skills.general.*;
import org.plugin.hardmore.entities.goals.skills.jumpToTarget.JumpToTarget;
import org.plugin.hardmore.entities.goals.skills.jumpToTarget.JumpToTargetDelta;
import org.plugin.hardmore.entities.goals.skills.jumpToTarget.RandomJump;
import org.plugin.hardmore.entities.goals.skills.other.RotateAnyGrounds;
import org.plugin.hardmore.entities.projectiles.HardShulkerBullet;
import org.plugin.hardmore.entities.skeleton.goals.RangedSniperAttackBehavior;
import org.plugin.hardmore.entities.skeleton.goals.SkeletonArcShotBehavior;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.handler.BossHandler;
import org.plugin.hardmore.utility.mixin.IShulkerBullet;
import org.plugin.hardmore.handler.CombatHandler;
import org.plugin.hardmore.items.ModItems;
import org.plugin.hardmore.network.packet.DragonBGMPacket;
import org.plugin.hardmore.player.AbstractActionTask;
import org.plugin.hardmore.player.PlayerActionManager;
import org.plugin.hardmore.utility.MobUtility;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.utility.TeamManager;
import org.plugin.hardmore.utility.record.ParticleSettings;
import org.plugin.hardmore.utility.record.SoundRecord;
import org.plugin.hardmore.utility.utility;
import org.plugin.hardmore.utility.ShulkerDataSync;

import org.plugin.hardmore.mixins.ShulkerAccessor;

import java.util.*;
import java.util.function.Supplier;

@EventBusSubscriber(modid = Hardmore.MODID)
public class EntityPatchHandler {

    public static String ATTRIBUTE_DEFALT_BOOST = "boost_nearby_player";
    
    private static class DelayedTask {
        int delay;
        Runnable task;
        DelayedTask(int delay, Runnable task) {
            this.delay = delay;
            this.task = task;
        }
    }
    private static final List<DelayedTask> DELAYED_TASKS = new ArrayList<>();

    @SubscribeEvent
    public static void CanHealCrystalBreak(ProjectileImpactEvent event) {
        if (event.getEntity() instanceof HealingEndCrystal crystal) {
            crystal.remove(Entity.RemovalReason.KILLED);
        }
    }

    @SubscribeEvent
    public static void FixEnderDragonImpactProjectile(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hitResult) {
            if (hitResult.getEntity() instanceof EnderDragon dragon && !dragon.level().isClientSide) {
                Projectile projectile = event.getProjectile();
                if (projectile.getOwner() instanceof LivingEntity) {
                    dragon.hurt(dragon.level().damageSources().mobProjectile(projectile, (LivingEntity) projectile.getOwner()), 1.0F);
                }
            }
        }
    }

    @SubscribeEvent
    public static void FixCanApplicableMobEffect(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (entity.getTags().contains("hardmore_strengthened")) {
            Holder<MobEffect> effect = event.getEffectInstance().getEffect();
            if (effect.equals(ModEffects.laceration) || effect.equals(ModEffects.weakness_status) || effect.equals(ModEffects.defeated)) {
                event.setResult(MobEffectEvent.Applicable.Result.APPLY);
                return;
            }
            if (effect.value().getCategory() == MobEffectCategory.HARMFUL) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
                return;
            }
        }
        if (entity instanceof WitherBoss || entity instanceof EnderDragon) {
            event.setResult(MobEffectEvent.Applicable.Result.APPLY);
        }
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof EnderDragon dragon) {
            if (dragon.getHealth() > 0 && dragon.getTags().contains("hardmore_no_healing")) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void DamagedEvent(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        DamageSource source = event.getSource();
        Entity sourceEntity = source.getEntity();

        if (entity instanceof Player player) {
            CompoundTag data = player.getPersistentData();
            if (data.getBoolean("hardmore_backslash_invulnerable") && !source.is(DamageTypes.GENERIC_KILL)) {
                event.setNewDamage(0);
                return;
            }
            if (source.is(DamageTypes.FALL) && data.getBoolean("hardmore_rush_fall_immune")) {
                data.remove("hardmore_rush_fall_immune");
                event.setNewDamage(0);
                return;
            }
        }

        if (entity.getName().getString().equals("dummy") && !source.is(DamageTypes.GENERIC_KILL)) {
            float originalDamage = event.getOriginalDamage();
            float realDamage = event.getNewDamage();

            net.minecraft.network.chat.Component message = net.minecraft.network.chat.Component.literal(
                    String.format("§e[Dummy] §fOriginalDamage: §b%.2f §f| Realdamage: §c%.2f", originalDamage, realDamage));
            
            if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                for (ServerPlayer p : serverLevel.getServer().getPlayerList().getPlayers()) {
                    p.displayClientMessage(message, false);
                }
            }

            if (entity instanceof net.minecraft.world.entity.Mob mob) {
                mob.setNoAi(true);
            }

            event.setNewDamage(0);
            return;
        }

        if (entity instanceof ServerPlayer serverPlayer) {
            AbstractActionTask task = PlayerActionManager.getActiveTask(serverPlayer);
            if (task != null && task.isActive()) {
                event.setNewDamage(event.getNewDamage() * 0.7f);
            }
        }

        if (entity.getTags().contains("hardmore_zombie_role_defender") && entity.isBlocking()) {
            CompoundTag data = entity.getPersistentData();
            float shieldHealth = data.contains("hardmore_defender_shield_health") ? data.getFloat("hardmore_defender_shield_health") : 60.0F;
            shieldHealth -= event.getOriginalDamage();
            if (shieldHealth <= 0) {
                entity.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                if (entity.level() instanceof ServerLevel level) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.0F, 0.8F + entity.getRandom().nextFloat() * 0.4F);
                    level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + 1.5, entity.getZ(), 10, 0.2, 0.2, 0.2, 0.05);
                }
                entity.removeTag("hardmore_zombie_role_defender");
                if (entity instanceof Mob mob) mob.setCustomName(Component.literal("Ex-Defender").withStyle(ChatFormatting.GRAY));
            } else {
                data.putFloat("hardmore_defender_shield_health", shieldHealth);
                if (entity.level() instanceof ServerLevel level) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 0.5F + entity.getRandom().nextFloat() * 0.5F);
                }
            }
        }

        if (sourceEntity instanceof Player attacker) {
            attacker.getPersistentData().putLong("hardmore_last_attack_tick", attacker.level().getGameTime());
            attacker.getPersistentData().putInt("hardmore_last_attack_target_id", entity.getId());
        }

        if (sourceEntity instanceof LivingEntity attacker && attacker.hasEffect(ModEffects.berserker)) {
            int amp = attacker.getEffect(ModEffects.berserker).getAmplifier();
            if (amp >= 1 && !org.plugin.hardmore.utility.DamageRecursionTracker.shouldIgnore(source)) {
                org.plugin.hardmore.utility.DamageRecursionTracker.handle(() -> {
                    float extraDamage = event.getOriginalDamage() * 0.5F;
                    entity.hurt(entity.level().damageSources().thorns(attacker), extraDamage);
                    if (entity.level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.SWEEP_ATTACK, entity.getX(), entity.getY() + 1.0, entity.getZ(), 1, 0, 0, 0, 0);
                        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.5F);
                    }
                });
            }
        }

        if (entity.hasEffect(ModEffects.berserker)) {
            event.setNewDamage(event.getNewDamage() * 1.3F);
        }

        if (CombatHandler.handleEvasion(entity, source)) {
            event.setNewDamage(0);
            return;
        }

        if (CombatHandler.handleParryAndBlock(entity, source)) {
            event.setNewDamage(0);
            return;
        }

        if (sourceEntity instanceof LivingEntity attacker) {
            CombatHandler.handleAdaptation(entity, attacker);
            event.setNewDamage(CombatHandler.applyAdaptationReduction(entity, attacker, event.getNewDamage()));
        }

        if (entity instanceof Mob mob && sourceEntity instanceof LivingEntity attacker) {
            if (!(entity instanceof Zombie && attacker instanceof Zombie)) {
                entity.invulnerableTime = 0;
                if (entity != attacker) {
                    for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : mob.goalSelector.getAvailableGoals()) {
                        if (wrappedGoal.getGoal() instanceof RandomTargetBehavior<?> targetBehavior) {
                            targetBehavior.addTarget(attacker);
                        }
                    }
                }
            }
        }

        if (entity instanceof WitherBoss wither) {
            event.setNewDamage(BossHandler.handleWitherDamageScaling(wither, source, event.getNewDamage()));
        }

        if (entity instanceof EnderDragon dragon) {
            event.setNewDamage(BossHandler.handleDragonDamageScaling(dragon, source, event.getNewDamage()));
        }

        if (entity.hasEffect(ModEffects.adrenaline)) {
            MobEffectInstance instance = entity.getEffect(ModEffects.adrenaline);
            if (instance != null) {
                event.setNewDamage(event.getNewDamage() * ((float) (instance.getAmplifier() + 1) / 10));
                if (entity instanceof Mob mob) {
                    for (Goal goal : mob.goalSelector.getAvailableGoals()) {
                        if (goal instanceof SkillHandler handler) handler.SkillProgress.increase(-instance.getAmplifier() - 1);
                    }
                }
            }
        }

        if (entity instanceof Shulker shulker && sourceEntity instanceof LivingEntity attacker) {
            // Prevent civil war: No damage between teamless shulkers
            if (attacker instanceof Shulker && shulker.getTeam() == null && attacker.getTeam() == null) {
                event.setNewDamage(0.0F);
                return;
            }

            // Shulker "Hard Shell" logic:
            if (shulker.getClientPeekAmount(0.0F) <= 0.01F) {
                // Damage is 0 when closed
                event.setNewDamage(0.0F);
                if (!org.plugin.hardmore.utility.DamageRecursionTracker.shouldIgnore(source)) {
                    org.plugin.hardmore.utility.DamageRecursionTracker.handle(() -> {
                        attacker.hurt(shulker.level().damageSources().thorns(shulker), event.getOriginalDamage() * 0.5F);
                    });
                }
                if (shulker.level() instanceof ServerLevel level) {
                    level.playSound(null, shulker.getX(), shulker.getY(), shulker.getZ(), SoundEvents.SHULKER_HURT_CLOSED, SoundSource.HOSTILE, 1.0F, 1.5F);
                    level.sendParticles(ParticleTypes.EXPLOSION, shulker.getX(), shulker.getY() + 0.5, shulker.getZ(), 1, 0, 0, 0, 0);
                }
            } else {
                // Always take only 1 damage when open
                event.setNewDamage(1.0F);
            }

            // Teleport Counter
            if (shulker.getRandom().nextFloat() < 0.2F) {
                if (shulker.level() instanceof ServerLevel level) {
                    ShulkerBullet bullet = new ShulkerBullet(level, shulker, attacker, shulker.getDirection().getAxis());
                    bullet.setPos(shulker.getX(), shulker.getY(), shulker.getZ());
                    level.addFreshEntity(bullet);
                    level.playSound(null, shulker.getX(), shulker.getY(), shulker.getZ(), SoundEvents.SHULKER_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.0F);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onTargetChange(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Zombie && event.getNewAboutToBeSetTarget() instanceof Zombie) {
            event.setCanceled(true);
        }
        if (event.getEntity() instanceof Shulker && event.getNewAboutToBeSetTarget() instanceof Shulker) {
            if (event.getEntity().getTeam() == null && event.getNewAboutToBeSetTarget().getTeam() == null) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void OnExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof EnderDragon) {
            event.setDroppedExperience(10000);
            return;
        }
        if (event.getEntity() instanceof Mob mob) {
            double multiplier = mob.getTags().contains("hardmore_strengthened") ? 5.0 : 1.0;
            for (String tag : mob.getTags()) {
                if (tag.startsWith("hardmore_boss_level_")) {
                    try {
                        int level = Integer.parseInt(tag.substring("hardmore_boss_level_".length()));
                        multiplier *= (1.0 + (double)level / 5.0);
                    } catch (NumberFormatException ignored) {}
                    break;
                }
            }
            event.setDroppedExperience((int) (event.getDroppedExperience() * multiplier));
        }
    }

    @SubscribeEvent
    public static void OnLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel world) {
            if (mob.getTags().contains("hardmore_strengthened")) {
                int level = 1;
                for (String tag : mob.getTags()) {
                    if (tag.startsWith("hardmore_boss_level_")) {
                        try { level = Integer.parseInt(tag.substring("hardmore_boss_level_".length())); } catch (NumberFormatException ignored) {}
                        break;
                    }
                }
                if (level > 1) {
                    int enchantChances = (level / 15) + 1;
                    for (int i = 0; i < enchantChances; i++) {
                        if (world.random.nextDouble() < 0.4) {
                            ItemStack enchantedBook = generateBossEnchantedBook(mob, level, world);
                            if (!enchantedBook.isEmpty()) mob.spawnAtLocation(enchantedBook);
                        }
                    }
                    Optional<ResourceKey<LootTable>> keyOpt = Optional.of(mob.getType().getDefaultLootTable());
                    int dropCount = level / 5;
                    LootTable table = world.getServer().reloadableRegistries().getLootTable(keyOpt.get());
                    LootParams params = new LootParams.Builder(world)
                            .withParameter(LootContextParams.THIS_ENTITY, mob)
                            .withParameter(LootContextParams.ORIGIN, mob.position())
                            .withParameter(LootContextParams.DAMAGE_SOURCE, event.getSource())
                            .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, event.getSource().getEntity())
                            .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, event.getSource().getDirectEntity())
                            .create(LootContextParamSets.ENTITY);
                    for (int i = 0; i < dropCount; i++) {
                        table.getRandomItems(params, mob::spawnAtLocation);
                    }
                }
            }
        }
    }

    public static ItemStack generateBossEnchantedBook(Mob mob, int level, ServerLevel world) {
        double score = (mob.getMaxHealth() * 50) + (mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * 30.0) + (mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 100.0) + (level * 10.0);
        int enchantCount = world.getLevelData().isHardcore() ? Math.min(8, 2 + level / 50) : Math.min(5, 1 + (level / 100));
        var registry = world.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        List<Holder.Reference<net.minecraft.world.item.enchantment.Enchantment>> enchantments = registry.holders().toList();
        if (enchantments.isEmpty()) return ItemStack.EMPTY;
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        for (int i = 0; i < enchantCount; i++) {
            Holder.Reference<net.minecraft.world.item.enchantment.Enchantment> enchantHolder = enchantments.get(world.random.nextInt(enchantments.size()));
            double scoreDelta = (mob instanceof Enemy) ? 1200 : 2200;
            int enchantLevel = utility.random.nextInt(Math.max(1, (int)(score / scoreDelta)));
            net.minecraft.world.item.enchantment.ItemEnchantments.Mutable mutable = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(book));
            mutable.set(enchantHolder, enchantLevel);
            EnchantmentHelper.setEnchantments(book, mutable.toImmutable());
        }
        return book;
    }

    @SubscribeEvent
    public static void BossBarTick(ServerTickEvent.Post event) {
        BossHandler.tickBossBars(event.getServer().overworld());

        // 疑似騎乗シュルカーの強制同期 (サーバーサイド)
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (Entity entity : level.getEntities().getAll()) {
                if (entity instanceof Shulker shulker && shulker.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID)) {
                    shulker.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_OWNER_ID).ifPresent(ownerId -> {
                        Player p = level.getPlayerByUUID(ownerId);
                        if (p != null && p.isAlive()) {
                            // 座標を強制的にプレイヤーの頭上に固定 (サーバー側)
                            shulker.absMoveTo(p.getX(), p.getY() + p.getBbHeight() + 0.5, p.getZ(), p.getYRot(), 0.0F);
                            shulker.setDeltaMovement(Vec3.ZERO);
                        }
                    });
                }
            }
        }

        if (!DELAYED_TASKS.isEmpty()) {
            List<DelayedTask> currentTasks = new ArrayList<>(DELAYED_TASKS);
            DELAYED_TASKS.clear();
            for (DelayedTask dt : currentTasks) {
                if (dt.delay <= 1) {
                    dt.task.run();
                } else {
                    dt.delay--;
                    DELAYED_TASKS.add(dt);
                }
            }
        }
    }

    // ... (Tick logic is elsewhere)
    // The previous instructions tell us to find handleShulkerDismount and onEntityInteract. Let's do a broader replacement.

    @SubscribeEvent
    public static void OnLivingTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity entity) {
            if (entity.level().isClientSide) return;
            CompoundTag data = entity.getPersistentData();
            
            // 友達シュルカーのターゲット常時同期
            if (entity instanceof Shulker shulker && data.getBoolean("hardmore_shulker_friend") && data.contains("hardmore_shulker_owner")) {
                UUID ownerId = data.getUUID("hardmore_shulker_owner");
                if (shulker.level() instanceof ServerLevel sl) {
                    Player owner = sl.getPlayerByUUID(ownerId);
                    if (owner != null && owner.isAlive()) {
                        LivingEntity target = owner.getLastHurtMob();
                        if (target == null || !target.isAlive() || shulker.isAlliedTo(target)) {
                            target = owner.getLastHurtByMob();
                        }
                        if (target != null && target.isAlive() && !shulker.isAlliedTo(target) && shulker.distanceToSqr(target) < 1024.0) {
                            shulker.setTarget(target);
                        } else if (shulker.getTarget() != null && (!shulker.getTarget().isAlive() || shulker.isAlliedTo(shulker.getTarget()))) {
                            shulker.setTarget(null);
                        }
                    }
                }
            }

            if (entity instanceof Mob mob && data.contains("hardmore_forced_target")) {
                String targetIdStr = data.getString("hardmore_forced_target");
                try {
                    UUID targetId = UUID.fromString(targetIdStr);
                    Entity target = ((ServerLevel) mob.level()).getEntity(targetId);
                    if (target instanceof LivingEntity livingTarget && target.isAlive()) {
                        mob.setTarget(livingTarget);
                        mob.setLastHurtByMob(livingTarget);
                    } else {
                        data.remove("hardmore_forced_target");
                    }
                } catch (IllegalArgumentException e) {
                    data.remove("hardmore_forced_target");
                }
            }

            if (data.contains("hardmore_absolute_defense_cooldown")) {
                int cooldown = data.getInt("hardmore_absolute_defense_cooldown");
                if (cooldown > 0) data.putInt("hardmore_absolute_defense_cooldown", cooldown - 1);
            }

            if (entity instanceof Player player) {
                if (data.contains("hardmore_missile_burst_count")) {
                    int count = data.getInt("hardmore_missile_burst_count");
                    if (count > 0) {
                        int delay = data.getInt("hardmore_missile_burst_delay");
                        if (delay <= 0) {
                            if (player.level() instanceof ServerLevel serverLevel) {
                                Entity target = null;
                                if (data.contains("hardmore_missile_burst_target")) {
                                    target = serverLevel.getEntity(data.getInt("hardmore_missile_burst_target"));
                                }
                                
                                org.plugin.hardmore.entities.projectiles.MissileEntity missile = new org.plugin.hardmore.entities.projectiles.MissileEntity(ModEntities.MISSILE.get(), serverLevel);
                                missile.setPos(player.getX(), player.getEyeY(), player.getZ());
                                if (target != null && target.isAlive()) {
                                    missile.setTarget(target);
                                }
                                missile.setExplosionPower(1.0F);
                                missile.setHomingDelay(10);
                                
                                Vec3 look = player.getLookAngle();
                                double vx = look.x * 0.5 + (serverLevel.random.nextDouble() - 0.5) * 0.5;
                                double vy = look.y * 0.5 + serverLevel.random.nextDouble() * 0.5;
                                double vz = look.z * 0.5 + (serverLevel.random.nextDouble() - 0.5) * 0.5;
                                missile.setDeltaMovement(new Vec3(vx, vy, vz));

                                serverLevel.addFreshEntity(missile);
                                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F + (serverLevel.random.nextFloat() - 0.5f) * 0.2f);
                            }
                            data.putInt("hardmore_missile_burst_count", count - 1);
                            data.putInt("hardmore_missile_burst_delay", 3);
                        } else {
                            data.putInt("hardmore_missile_burst_delay", delay - 1);
                        }
                    } else {
                        data.remove("hardmore_missile_burst_count");
                        data.remove("hardmore_missile_burst_delay");
                        data.remove("hardmore_missile_burst_target");
                    }
                }
            }

            if (entity instanceof EnderDragon dragon && dragon.isAlive()) {
                if (dragon.getHealth() <= dragon.getMaxHealth() * 0.1F) dragon.addTag("hardmore_no_healing");
                if (!dragon.hasEffect(ModEffects.adrenaline)) dragon.addEffect(new MobEffectInstance(ModEffects.adrenaline, MobEffectInstance.INFINITE_DURATION, 0, false, false));
                if (dragon.tickCount % 2 == 0) {
                    float hpRatio = dragon.getHealth() / dragon.getMaxHealth();
                    int particleCount = hpRatio <= 0.1F ? 15 : (hpRatio <= 0.5F ? 8 : 4);
                    double range = 12.0;
                    for (int i = 0; i < particleCount; i++) {
                        double dx = (dragon.getRandom().nextDouble() - 0.5) * range;
                        double dy = dragon.getRandom().nextDouble() * range * 0.5;
                        double dz = (dragon.getRandom().nextDouble() - 0.5) * range;
                        net.minecraft.core.particles.ParticleOptions type = hpRatio <= 0.1F ? (dragon.getRandom().nextBoolean() ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SOUL) : (hpRatio <= 0.5F ? (dragon.getRandom().nextBoolean() ? ParticleTypes.WITCH : ParticleTypes.DRAGON_BREATH) : ParticleTypes.DRAGON_BREATH);
                        ((ServerLevel)dragon.level()).sendParticles(type, dragon.getX() + dx, dragon.getY() + dy, dragon.getZ() + dz, 1, 0, 0, 0, 0.05);
                    }
                }
                if (dragon.tickCount % 20 == 0) {
                    float hpRatio = dragon.getHealth() / dragon.getMaxHealth();
                    int track = hpRatio <= 0.1F ? 3 : (hpRatio <= 0.5F ? 2 : 1);
                    PacketDistributor.sendToPlayersNear((ServerLevel) dragon.level(), null, dragon.getX(), dragon.getY(), dragon.getZ(), 500.0, new DragonBGMPacket(dragon.getUUID(), dragon.getId(), track, true));
                }
                if (dragon.getHealth() <= dragon.getMaxHealth() * 0.5F) {
                    float hpRatio = dragon.getHealth() / dragon.getMaxHealth();
                    for (Goal goal : dragon.goalSelector.getAvailableGoals()) {
                        if (goal instanceof SkillHandler skills) {
                            skills.setProgressMultiplier(hpRatio <= 0.1F ? 4 : 2);
                            if (!skills.hasSkill(SummonHealOrbSkill.class)) {
                                skills.register(new SummonHealOrbSkill(dragon, 30, 60, 0));
                                TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler = null;
                                for (Goal g : dragon.goalSelector.getAvailableGoals()) if (g instanceof TaskHandler<?, ?> th) { handler = (TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState>) th; break; }
                                if (handler != null) {
                                    skills.register(new EarthquakeSlam<>(dragon, 35, 0, 0, 15.0, 12.0, 12.0F, handler));
                                    skills.register(new HammerDown<>(dragon, 60, 0, 0, handler));
                                    skills.register(new AstralRuination<>(dragon, 50.0, 0, -10, 100.0F, 10, handler));
                                    skills.register(new GlacialBlast<>(dragon, 40.0, 0, 0, 15.0, 8.0, 8.0F, handler));
                                    skills.register(new AstralMeteorStrike<>(dragon, 70.0, 0, 0, handler));
                                    skills.register(new IceSpikes<>(dragon, 35, 0, 0, 20.0, 12.0, handler));
                                    skills.register(new LeafStorm<>(dragon, 40, 0, 0, 15.0, 10.0, handler));
                                    skills.register(new LightningStorm<>(dragon, 45, 0, 0, 25.0, 15.0, handler));
                                    skills.register(new Sandstorm<>(dragon, 30, 0, 0, 15.0, 12.0, handler));
                                    skills.register(new SolarFlare<>(dragon, 40, 0, 0, 20.0, 8.0, handler));
                                    skills.register(new ChainLightning<>(dragon, 45, 0, 0, 30.0, 15.0, handler));
                                    skills.register(new Whirlwind<>(dragon, 30, 0, 0, 10.0, 8.0, handler));
                                    skills.register(new EarthRipple<>(dragon, 40, 0, 0, 15.0, 12, handler));
                                    skills.register(new AbyssalGrasp<>(dragon, 35, 0, 0, 20.0, 20.0, handler));
                                }
                                for (AbstractSkill skill : skills.skills) {
                                    if (skill.getClass().getPackageName().contains(".dragon")) skill.setProbability(skill.GetProbability() * 3.0);
                                    else skill.setProbability(skill.GetProbability() * 0.8);
                                }
                                dragon.setGlowingTag(true);
                                dragon.level().playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 20.0F, 1.5F);
                                for (Player player : dragon.level().players()) player.displayClientMessage(Component.literal("§4§lエンダードラゴンが狂暴化しました！！"), true);
                            }
                            break;
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onMobSpawn(FinalizeSpawnEvent event) {
        if (event.getLevel() instanceof ServerLevel world && world.dimension() == net.minecraft.world.level.Level.END) {
            if (event.getEntity() instanceof EnderMan) {
                if (event.getEntity().distanceToSqr(0, event.getY(), 0) <= 250 * 250) {
                    event.setSpawnCancelled(true);
                    event.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void OnDisplayTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity instanceof net.minecraft.world.entity.Display.BlockDisplay display && display.getPersistentData().contains("hardmore_mark_life")) {
            int life = display.getPersistentData().getInt("hardmore_mark_life");
            if (life <= 0) display.discard(); else display.getPersistentData().putInt("hardmore_mark_life", life - 1);
        }
    }

    @SubscribeEvent
    public static void OnBossDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        BossHandler.removeBossBar(entity.getUUID());
        if (entity instanceof EnderDragon dragon) {
            PacketDistributor.sendToAllPlayers(new DragonBGMPacket(dragon.getUUID(), dragon.getId(), 0, false));
            if (dragon.level() instanceof ServerLevel world) {
                Component victoryMessage = Component.literal("§6§l【討伐完了】 エンダードラゴンが英雄たちの手によって倒されました！");
                for (Player player : world.players()) {
                    player.displayClientMessage(victoryMessage, false);
                    world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1.0F, 1.0F);
                    world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 1.0F, 1.0F);
                }
                org.plugin.hardmore.entities.goals.skills.dragon.DragonBreathUtility.restoreIsland(world, new net.minecraft.core.BlockPos(0, 65, 0), 150);
            }
        }
        if (entity.getTags().contains("hardmore_trial_boss") && !entity.level().isClientSide) {
            int bossLevel = 0;
            for (String tag : entity.getTags()) if (tag.startsWith("hardmore_boss_level_")) { try { bossLevel = Integer.parseInt(tag.substring("hardmore_boss_level_".length())); } catch (NumberFormatException ignored) {} break; }
            if (bossLevel == Config.bossLevelCap) {
                Config.bossLevelCap += 10;
                Config.save();
                Component message = Component.literal("試練が達成されました！ボスの最大レベルが ").append(Component.literal(String.valueOf(Config.bossLevelCap)).withStyle(ChatFormatting.GOLD)).append(" に上昇しました！");
                for (Player player : entity.level().players()) { player.displayClientMessage(message, false); player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F); }
            }
        }
    }

    @SubscribeEvent
    public static void OnEntityLeave(EntityLeaveLevelEvent event) {
        BossHandler.removeBossBar(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect().equals(MobEffects.POISON)) {
            LivingEntity entity = event.getEntity();
            var maxHealth = entity.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.removeModifier(ResourceLocation.fromNamespaceAndPath("hardmore", "poison_health_reduction"));
                double reductionAmount = -0.03 * (event.getEffectInstance().getAmplifier() + 1);
                maxHealth.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        ResourceLocation.fromNamespaceAndPath("hardmore", "poison_health_reduction"),
                        reductionAmount,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                if (entity.getHealth() > entity.getMaxHealth()) {
                    entity.setHealth(entity.getMaxHealth());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onEffectRemove(MobEffectEvent.Remove event) {
        if (event.getEffect().equals(MobEffects.POISON)) {
            LivingEntity entity = event.getEntity();
            var maxHealth = entity.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.removeModifier(ResourceLocation.fromNamespaceAndPath("hardmore", "poison_health_reduction"));
            }
        }
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null && event.getEffectInstance().getEffect().equals(MobEffects.POISON)) {
            LivingEntity entity = event.getEntity();
            var maxHealth = entity.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.removeModifier(ResourceLocation.fromNamespaceAndPath("hardmore", "poison_health_reduction"));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        handleShulkerDismount(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        handleShulkerDismount(event.getEntity());
    }

    private static void handleShulkerDismount(Player player) {
        if (!player.level().isClientSide && player.isShiftKeyDown()) {
            // 同じティック内での「乗せる」と「おろす」の重複を防止
            long lastMount = player.getPersistentData().getLong("hardmore_last_shulker_mount_tick");
            if (player.level().getGameTime() == lastMount) return;

            // 疑似騎乗中のシュルカーを探す (付近 2ブロック以内)
            List<Shulker> shulkers = player.level().getEntitiesOfClass(Shulker.class, player.getBoundingBox().inflate(2.0), 
                s -> s.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID));
            
            for (Shulker shulker : shulkers) {
                // オーナー確認
                if (shulker.getPersistentData().contains("hardmore_shulker_owner")) {
                    UUID ownerId = shulker.getPersistentData().getUUID("hardmore_shulker_owner");
                    if (!ownerId.equals(player.getUUID())) continue;
                }

                // 疑似騎乗解除
                var scale = shulker.getAttribute(Attributes.SCALE);
                if (scale != null) scale.setBaseValue(1.0);

                shulker.getEntityData().set(ShulkerDataSync.DATA_PSEUDO_RIDING_ID, false);
                shulker.getEntityData().set(ShulkerDataSync.DATA_PSEUDO_RIDING_OWNER_ID, java.util.Optional.empty());
                
                shulker.getPersistentData().putBoolean("hardmore_pseudo_riding", false);
                shulker.setAirSupply(300);
                shulker.noPhysics = false;

                double snapX = net.minecraft.util.Mth.floor(player.getX()) + 0.5;
                double snapY = net.minecraft.util.Mth.floor(player.getY() + 0.5);
                double snapZ = net.minecraft.util.Mth.floor(player.getZ()) + 0.5;
                shulker.moveTo(snapX, snapY, snapZ);
                shulker.absMoveTo(snapX, snapY, snapZ);

                player.displayClientMessage(Component.literal("§dシュルカーを降ろしました。"), true);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getTarget() instanceof Shulker shulker && !shulker.level().isClientSide) {
            Player player = event.getEntity();
            ItemStack stack = event.getItemStack();

            // すでに友達の場合の追加アクション
            if (shulker.getTags().contains("hardmore_shulker_friend")) {
                if (player.isShiftKeyDown()) {
                    boolean isPseudoRiding = shulker.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID);
                    if (isPseudoRiding) {
                        // 降ろす (疑似騎乗解除)
                        var scale = shulker.getAttribute(Attributes.SCALE);
                        if (scale != null) scale.setBaseValue(1.0);

                        shulker.getEntityData().set(ShulkerDataSync.DATA_PSEUDO_RIDING_ID, false);
                        shulker.getEntityData().set(ShulkerDataSync.DATA_PSEUDO_RIDING_OWNER_ID, java.util.Optional.empty());
                        
                        shulker.getPersistentData().putBoolean("hardmore_pseudo_riding", false);
                        shulker.setAirSupply(300);
                        shulker.noPhysics = false;

                        double snapX = net.minecraft.util.Mth.floor(player.getX()) + 0.5;
                        double snapY = net.minecraft.util.Mth.floor(player.getY() + 0.5);
                        double snapZ = net.minecraft.util.Mth.floor(player.getZ()) + 0.5;
                        shulker.moveTo(snapX, snapY, snapZ);
                        shulker.absMoveTo(snapX, snapY, snapZ);

                        player.displayClientMessage(Component.literal("§dシュルカーを降ろしました。"), true);
                    } else {
                        // 乗せる (疑似騎乗開始)
                        ((ShulkerAccessor) shulker).invokeSetAttachFace(net.minecraft.core.Direction.DOWN);
                        
                        shulker.getEntityData().set(ShulkerDataSync.DATA_PSEUDO_RIDING_ID, true);
                        shulker.getEntityData().set(ShulkerDataSync.DATA_PSEUDO_RIDING_OWNER_ID, java.util.Optional.of(player.getUUID()));
                        
                        shulker.getPersistentData().putBoolean("hardmore_pseudo_riding", true);
                        shulker.getPersistentData().putUUID("hardmore_shulker_owner", player.getUUID());

                        // 位置の強制同期
                        shulker.absMoveTo(player.getX(), player.getY() + 2.0, player.getZ());

                        var scale = shulker.getAttribute(Attributes.SCALE);
                        if (scale != null) scale.setBaseValue(0.5);

                        player.getPersistentData().putLong("hardmore_last_shulker_mount_tick", player.level().getGameTime());
                        player.displayClientMessage(Component.literal("§dシュルカーを頭に乗せました！"), true);
                    }
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    return;
                }
            }

            if (stack.is(Items.CHORUS_FRUIT)) {
                if (shulker.getTarget() == null) {
                    if (!event.getEntity().getAbilities().instabuild) {
                        stack.shrink(1);
                    }

                    if (shulker.getRandom().nextFloat() < 0.20F) {
                        shulker.addTag("hardmore_shulker_friend");
                        shulker.getPersistentData().putBoolean("hardmore_shulker_friend", true);
                        shulker.getPersistentData().putUUID("hardmore_shulker_owner", player.getUUID());

                        ((ServerLevel) shulker.level()).sendParticles(ParticleTypes.HEART, shulker.getX(), shulker.getY() + 1.0, shulker.getZ(), 5, 0.3, 0.3, 0.3, 0.05);
                        shulker.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 1.5F);
                        TeamManager.joinPlayerTeam(shulker,player);
                        event.getEntity().displayClientMessage(Component.literal("§dシュルカーと友達になりました！"), true);
                    } else {
                        ((ServerLevel) shulker.level()).sendParticles(ParticleTypes.SMOKE, shulker.getX(), shulker.getY() + 1.0, shulker.getZ(), 5, 0.2, 0.2, 0.2, 0.02);
                        shulker.playSound(SoundEvents.SHULKER_HURT_CLOSED, 1.0F, 1.0F);
                    }
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                }
            }
        }
    }

    @SubscribeEvent
    public static void MobSpawnMixin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ShulkerBullet vanillaBullet && event.getEntity().getType() == EntityType.SHULKER_BULLET && event.getLevel() instanceof ServerLevel world) {
            spawnRandomHardShulkerBullet(vanillaBullet, world);
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof Mob entity) || !(event.getLevel() instanceof ServerLevel world)) return;
        boolean strengthened = MobReinforcement(event.getEntity(), world, event.loadedFromDisk());
        if (strengthened) {
            entity.addTag("hardmore_strengthened");
            if (MobUtility.hasSpecializedRole(entity) && !event.loadedFromDisk()) {
                var speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) speed.setBaseValue(speed.getBaseValue() + 0.3);
            }
        }
        int existingLevel = -1;
        for (String tag : entity.getTags()) if (tag.startsWith("hardmore_boss_level_")) { try { existingLevel = Integer.parseInt(tag.substring("hardmore_boss_level_".length())); } catch (NumberFormatException ignored) {} break; }
        if (existingLevel != -1) {
            BossHandler.initBossBar(entity, existingLevel);
            setupBossGoals(entity, world, existingLevel);
        } else if (!event.loadedFromDisk()) {
            if (!entity.getTags().contains("BOSS_SUMMON") && !entity.getTags().contains("MOB_SUMMONED") && !(entity instanceof EnderDragon)) {
                if (entity.getTags().contains("hardmore_slime_offspring")) {
                    int parentLevel = -1;
                    for (String tag : entity.getTags()) if (tag.startsWith("hardmore_parent_boss_level_")) { try { parentLevel = Integer.parseInt(tag.substring("hardmore_parent_boss_level_".length())); } catch (NumberFormatException ignored) {} break; }
                    if (parentLevel > 1) {
                        double chance = (world.getLevelData().isHardcore() ? 0.03 : 0.02);
                        if (world.random.nextDouble() < chance) setupBoss(entity, world, world.random.nextInt(1, parentLevel));
                    }
                } else {
                    double chance = (entity instanceof TamableAnimal) ? 0.1 : (world.getLevelData().isHardcore() ? 0.03 : 0.02);
                    if (world.random.nextDouble() < chance) setupBoss(entity, world);
                }
            }
        }
    }

    public static boolean MobReinforcement(Entity entity, ServerLevel world, boolean loadedFromDisk) {
        if (entity instanceof Zombie zombie) setupZombie(zombie, world, loadedFromDisk);
        else if (entity instanceof AbstractSkeleton skeleton) setupSkeleton(skeleton, world, loadedFromDisk);
        else if (entity instanceof Spider spider) setupSpider(spider, world);
        else if (entity instanceof Creeper creeper) setupCreeper(creeper, world);
        else if (entity instanceof Witch witch) setupWitch(witch, world);
        else if (entity instanceof EnderMan enderMan) setupEnderMan(enderMan, world);
        else if (entity instanceof PiglinBrute brute) setupPiglinBrute(brute, world);
        else if (entity instanceof WitherBoss wither) setupWither(wither, world);
        else if (entity instanceof EnderDragon dragon) setupEnderDragon(dragon, world);
        else if (entity instanceof Vex vex) setupVex(vex, world, loadedFromDisk);
        else if (entity instanceof Ghast ghast) setupGhast(ghast, world);
        else if (entity instanceof Blaze blaze) setupBlaze(blaze, world);
        else if (entity instanceof Shulker shulker) setupShulker(shulker, world);
        else if (entity instanceof Warden || entity instanceof Evoker || entity instanceof WitherSkeleton) return true;
        else return false;
        return true;
    }

    public static void setupShulker(Shulker entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(20.0);
        entity.setHealth(20.0F);
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange * 2.0);

        entity.targetSelector.getAvailableGoals().removeIf(goal -> 
            goal.getGoal() instanceof NearestAttackableTargetGoal<?> || 
            goal.getGoal() instanceof net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<?>
        );

        entity.targetSelector.addGoal(1, new HurtByTargetGoal(entity, Shulker.class).setAlertOthers());

        entity.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(entity, Player.class, 10, true, false, target -> {
            if (target instanceof Player player) {
                // 友達になっているプレイヤーは無視する
                if (entity.getPersistentData().getBoolean("hardmore_shulker_friend")) return false;

                Item item = player.getMainHandItem().getItem();
                return item instanceof net.minecraft.world.item.TieredItem || 
                       item instanceof net.minecraft.world.item.ProjectileWeaponItem || 
                       item instanceof net.minecraft.world.item.TridentItem ||
                       item instanceof net.minecraft.world.item.MaceItem ||
                       item == ModItems.MACHINGUN.get() ||
                       item == ModItems.SNIPER.get();
            }
            return false;
        }));

        entity.goalSelector.addGoal(2, new org.plugin.hardmore.entities.goals.ShulkerSeekTeleportGoal(entity));

        SkillHandler skills = null;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : entity.goalSelector.getAvailableGoals()) if (wrappedGoal.getGoal() instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null) {
            skills = new SkillHandler(entity, world.random.nextInt(20, 150), 10);
            skills.loadFromNBT();
            entity.goalSelector.addGoal(1, skills);
            final SkillHandler finalSkills = skills;
            TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler = new TaskHandler<>(true, new ActionTaskOption<>(() -> finalSkills, () -> entity, entity::getTarget));
            entity.goalSelector.addGoal(0, handler);
        }
    }

    public static final ResourceLocation BOSS_HP_MODIFIER = ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "boss_hp");
    public static final ResourceLocation BOSS_DAMAGE_MODIFIER = ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "boss_damage");
    public static final ResourceLocation BOSS_SPEED_MODIFIER = ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "boss_speed");
    public static final ResourceLocation BOSS_SCALE_MODIFIER = ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "boss_scale");

    public static void setupBoss(Mob entity, ServerLevel world) {
        setupBoss(entity, world, world.random.nextInt(1, Config.bossLevelCap + 1));
    }

    public static void setupBoss(Mob entity, ServerLevel world, int level) {
        if (MobUtility.hasSpecializedRole(entity)) return;
        entity.addTag("hardmore_boss_level_" + level);
        entity.addTag("hardmore_strengthened");
        BossHandler.initBossBar(entity, level);
        AttributeMap attributes = entity.getAttributes();

        if (attributes.hasAttribute(Attributes.MAX_HEALTH)) {
            double hpMultiplier = world.getLevelData().isHardcore() ? (0.2 + (level * 0.05)) : (0.5 + (level * 0.1));
            var instance = attributes.getInstance(Attributes.MAX_HEALTH);
            if (instance != null) {
                instance.removeModifier(BOSS_HP_MODIFIER);
                instance.addPermanentModifier(new AttributeModifier(BOSS_HP_MODIFIER, hpMultiplier, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                entity.setHealth(entity.getMaxHealth());
            }
        }
        if (attributes.hasAttribute(Attributes.ATTACK_DAMAGE)) {
            double damageMultiplier = world.getLevelData().isHardcore() ? (0.1 + (level * 0.02)) : (0.2 + (level * 0.03));
            var instance = attributes.getInstance(Attributes.ATTACK_DAMAGE);
            if (instance != null) {
                instance.removeModifier(BOSS_DAMAGE_MODIFIER);
                instance.addPermanentModifier(new AttributeModifier(BOSS_DAMAGE_MODIFIER, damageMultiplier, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        if (attributes.hasAttribute(Attributes.MOVEMENT_SPEED)) {
            double speedBonus = 0.1 + (level * 0.002);
            var instance = attributes.getInstance(Attributes.MOVEMENT_SPEED);
            if (instance != null) {
                instance.removeModifier(BOSS_SPEED_MODIFIER);
                instance.addPermanentModifier(new AttributeModifier(BOSS_SPEED_MODIFIER, speedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        if (attributes.hasAttribute(Attributes.SCALE)) {
            double scaleBonus = Math.min(3.0, 0.1 + (level * 0.001)); // 原典が 1.1 + ... なので 0.1 + ...
            var instance = attributes.getInstance(Attributes.SCALE);
            if (instance != null) {
                instance.removeModifier(BOSS_SCALE_MODIFIER);
                instance.addPermanentModifier(new AttributeModifier(BOSS_SCALE_MODIFIER, scaleBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }

        entity.setGlowingTag(true);
        entity.setCustomName(Component.literal("[Lv." + level + "] ").append(entity.getType().getDescription()).withStyle(style -> style.withColor(0xFF0000).withBold(true)));
        entity.setCustomNameVisible(true);
        if (!(entity instanceof Enemy) && !(entity instanceof NeutralMob)) {
            if (entity instanceof PathfinderMob pathfinderMob) {
                entity.targetSelector.addGoal(1, new HurtByTargetGoal(pathfinderMob));
                entity.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(pathfinderMob, 1.2D, false));
                entity.goalSelector.getAvailableGoals().removeIf(g -> g.getGoal() instanceof net.minecraft.world.entity.ai.goal.PanicGoal);
            }
        }
        setupBossGoals(entity, world, level);
    }

    public static void setupBossGoals(Mob entity, ServerLevel world, int level) {
        SkillHandler skills = null;
        for (Goal goal : entity.goalSelector.getAvailableGoals()) if (goal instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null) {
            skills = new SkillHandler(entity, 100, 10, level);
            skills.loadFromNBT();
            entity.goalSelector.addGoal(1, skills);
        } else skills.setLevel(level);
        int reduction = (int) (level * 0.5);
        skills.SkillProgress.setMax(Math.max(15, skills.SkillProgress.getModifiedMax() - reduction));
        skills.SkillProgress.setMin(Math.max(1, skills.SkillProgress.getModifiedMin() - reduction));
        addRandomSkills(entity, skills, world, level, new Random(entity.getUUID().getMostSignificantBits() ^ entity.getUUID().getLeastSignificantBits()));
    }

    public static void addRandomSkills(Mob entity, SkillHandler skills, ServerLevel world, int level, Random random) {
        TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> taskHandler = null;
        for (Goal goal : entity.goalSelector.getAvailableGoals()) if (goal instanceof TaskHandler<?, ?> handler) { taskHandler = (TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState>) handler; break; }
        if (taskHandler == null) {
            taskHandler = new TaskHandler<>(true, new ActionTaskOption<>(() -> skills, () -> entity, entity::getTarget));
            entity.goalSelector.addGoal(0, taskHandler);
        }
        final TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> finalTaskHandler = taskHandler;
        List<Supplier<AbstractSkill>> skillPool = new ArrayList<>();
        int coolRed = (int)(level * 0.5);
        double moveBonus = level * 0.1;
        java.util.function.Function<Double, Double> jitter = (base) -> base + (random.nextDouble() * 30.0 - 15.0);
        skillPool.add(() -> new SummonDependent<>(entity, 30, jitter.apply(30.0), 5, 5 - coolRed, () -> new Creeper(EntityType.CREEPER, world), true));
        skillPool.add(() -> new SummonDependent<>(entity, 30, jitter.apply(30.0), 5, 5 - coolRed, () -> new Witch(EntityType.WITCH, world), true));
        skillPool.add(() -> new SummonDependent<>(entity, 30, jitter.apply(30.0), 5, 5 - coolRed, () -> new WitherSkeleton(EntityType.WITHER_SKELETON, world), true));
        skillPool.add(() -> new ExplodeDash<>(entity, 40, jitter.apply(40.0), 0, 10 - coolRed, 4, 6, 2, finalTaskHandler));
        skillPool.add(() -> new ProjectileShot<>(entity, 30, jitter.apply(30.0), 0, -coolRed, new Progress(0, 3 + (level / 100), 1), new Progress(0, 5, 1), () -> new WitherSkull(EntityType.WITHER_SKULL, world), 1.5F, 1.0F, new SoundRecord(SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.0f, 1.2f), new ParticleSettings(ParticleTypes.SOUL, 20, 0, 0, 0, 0.2)));
        skillPool.add(() -> new TeleportAction(entity, 50, jitter.apply(60.0 + moveBonus), 10, -70 - coolRed, new Teleport(entity, new SimpleParticleDelta(30, 1F, SimpleParticleDelta.ZeroSet), new SimpleParticleDelta(20, 0.2F, SimpleParticleDelta.ZeroSet), ParticleTypes.PORTAL, ParticleTypes.DRAGON_BREATH, 10, 3, 10)));
        skillPool.add(() -> new RandomMove<>(entity, jitter.apply(50.0 + moveBonus), 5, 0, finalTaskHandler, 3, 7, SoundEvents.WITHER_SHOOT, 5 - coolRed));
        skillPool.add(() -> new IceSpikes<>(entity, jitter.apply(30.0), 0, -coolRed, 10.0, 10.0, finalTaskHandler));
        skillPool.add(() -> new Shockwave<>(entity, jitter.apply(40.0), 0, -coolRed, 8.0, 8.0, finalTaskHandler));
        skillPool.add(() -> new Whirlwind<>(entity, jitter.apply(30.0), 0, -coolRed, 5.0, 4.0, finalTaskHandler));
        skillPool.add(() -> new EarthRipple<>(entity, jitter.apply(45.0), 0, -coolRed, 12.0, 8, finalTaskHandler));
        skillPool.add(() -> new FlameCircle<>(entity, jitter.apply(30.0), 0, -coolRed, 10.0, 7, finalTaskHandler));
        skillPool.add(() -> new MeteorRain<>(entity, 50, jitter.apply(50.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new StaticCharge<>(entity, jitter.apply(25.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new VenomMist<>(entity, jitter.apply(35.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new SpiralEvokerFangs<>(entity, jitter.apply(30.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new SolarFlare<>(entity, jitter.apply(40.0), 0, -coolRed, 15.0, 5.0, finalTaskHandler));
        skillPool.add(() -> new BloodScythe<>(entity, jitter.apply(50.0), 0, -coolRed, 6.0, 6.0, finalTaskHandler));
        skillPool.add(() -> new ToxicMist<>(entity, jitter.apply(35.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new ChainLightning<>(entity, jitter.apply(45.0), 0, -coolRed, 10.0, 8.0, finalTaskHandler));
        skillPool.add(() -> new Displacement<>(entity, jitter.apply(30.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new GuardianShield<>(entity, jitter.apply(60.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new SonicBoom<>(entity, 15, jitter.apply(40.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new VampiricTouch<>(entity, jitter.apply(55.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new LeafStorm<>(entity, jitter.apply(40.0), 0, -coolRed, 8.0, 8.0, finalTaskHandler));
        skillPool.add(() -> new AbyssalGrasp<>(entity, jitter.apply(35.0), 0, -coolRed, 15.0, 15.0, finalTaskHandler));
        skillPool.add(() -> new FinalCountdown<>(entity, jitter.apply(100.0), 0, -coolRed, 12.0, 12.0, finalTaskHandler));
        skillPool.add(() -> new FromTheShadow(entity, 50.0, jitter.apply(100.0).intValue(), 10, new MobEffectDelta(100, 0)));
        skillPool.add(() -> new AbyssalShackles<>(entity, jitter.apply(60.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new GlacialBlast<ActionTaskOption<SkillHandler, Mob, LivingEntity>>(entity, jitter.apply(40.0), 0, -coolRed, 12.0, 5.0, 5.0F, finalTaskHandler));
        skillPool.add(() -> new ThunderBolt<>(entity, jitter.apply(35.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new AstralGravityInversion<>(entity, jitter.apply(90.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new AstralMeteorStrike<>(entity, jitter.apply(70.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new AstralNebula<>(entity, jitter.apply(150.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new AstralSoulSiphon<ActionTaskOption<SkillHandler, Mob, LivingEntity>>(entity, jitter.apply(80.0), 0, -coolRed, 2.0F, 0.5F, finalTaskHandler));
        skillPool.add(() -> new ArrowRain(entity, 30.0, jitter.apply(50.0), -coolRed, new ArrowRainDelta(1.5F, 10.0, 20)));
        skillPool.add(() -> new InfernalDash<>(entity, jitter.apply(45.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new HeadBeamSkill<>(entity, 30, jitter.apply(30.0), 0, -coolRed, 1.0F, 40, finalTaskHandler));
        //skillPool.add(() -> new BossifySkill<>(entity, 15.0, jitter.apply(40.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new CallOfTheHorde<>(entity, jitter.apply(45.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new GaleForce<>(entity, jitter.apply(40.0), 0, -coolRed, 12.0, 10.0, finalTaskHandler));
        skillPool.add(() -> new GravitySingularity<>(entity, 15.0, jitter.apply(40.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new VolcanicEruption<>(entity, jitter.apply(35.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new ShulkerChaosBullet<>(entity, jitter.apply(40.0), 0, -coolRed, finalTaskHandler));
        skillPool.add(() -> new BeamTurret<>(entity, jitter.apply(35.0), 0, -coolRed, finalTaskHandler));
        if (entity.getTags().contains("hardmore_astral_boss")) {
            skillPool.add(() -> new SummonHealOrbSkill(entity, jitter.apply(100.0), 0, -coolRed));
            skillPool.add(() -> new EarthquakeSlam<>(entity, jitter.apply(35.0), 0, -coolRed, 12.0, 8.0, 8.0F, finalTaskHandler));
            skillPool.add(() -> new HammerDown<>(entity, 60, 0, 0, finalTaskHandler));
            skillPool.add(() -> new AstralVoidPull<>(entity, 60.0, 0, -20, finalTaskHandler));
            skillPool.add(() -> new AstralRuination<>(entity, 50.0, 0, -10, 100.0F, 10, finalTaskHandler));
        }
        Collections.shuffle(skillPool, random);
        int targetSkillCount = world.getLevelData().isHardcore() ? 1 + (level / 5) : 1 + (level / 10);
        for (int i = 0; i < Math.min(targetSkillCount, skillPool.size()); i++) skills.register(skillPool.get(i).get());
    }

    public static void setupZombie(Zombie entity, ServerLevel world, boolean loadedFromDisk) {
        MobUtility.giveGunIfLucky(entity, loadedFromDisk, ModItems.MACHINGUN, 0.4, 0.005F);
        if (!loadedFromDisk) {
            if (!MobUtility.hasSpecializedRole(entity)) {
                double roll = world.random.nextDouble();
                if (roll < 0.05) entity.addTag("hardmore_zombie_role_swordmaster");
                else if (roll < 0.15) entity.addTag("hardmore_zombie_role_commander");
                else if (roll < 0.25) entity.addTag("hardmore_zombie_role_healer");
                else if (roll < 0.35) entity.addTag("hardmore_zombie_role_crafter");
                else if (roll < 0.40) entity.addTag("hardmore_zombie_role_defender");
                else if (roll < 0.45) entity.addTag("hardmore_zombie_role_grenadier");
            }
            if (entity.getTags().contains("hardmore_zombie_role_swordmaster")) {
                entity.setCustomName(Component.literal("Zombie Sword Master").withStyle(ChatFormatting.LIGHT_PURPLE));
                entity.setCustomNameVisible(true);
                entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                entity.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                EnchantmentHelper.enchantItem(entity.getRandom(), entity.getMainHandItem(), 20, world.registryAccess(), Optional.empty());
            } else if (entity.getTags().contains("hardmore_zombie_role_commander")) {
                entity.setCustomName(Component.literal("Zombie Commander").withStyle(ChatFormatting.RED));
                entity.setCustomNameVisible(true);
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            } else if (entity.getTags().contains("hardmore_zombie_role_defender")) {
                entity.setCustomName(Component.literal("Zombie Defender").withStyle(ChatFormatting.BLUE));
                entity.setCustomNameVisible(true);
                entity.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                AttributeMap map = entity.getAttributes();
                if (map.hasAttribute(Attributes.MAX_HEALTH)) map.getInstance(Attributes.MAX_HEALTH).setBaseValue(entity.getMaxHealth() * 2.0);
                entity.setHealth(entity.getMaxHealth());
                if (map.hasAttribute(Attributes.KNOCKBACK_RESISTANCE)) map.getInstance(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.7);
            } else if (entity.getTags().contains("hardmore_zombie_role_healer")) {
                entity.setCustomName(Component.literal("Zombie Healer").withStyle(ChatFormatting.GREEN));
                entity.setCustomNameVisible(true);
            } else if (entity.getTags().contains("hardmore_zombie_role_crafter")) {
                entity.setCustomName(Component.literal("Zombie Crafter").withStyle(ChatFormatting.GOLD));
                entity.setCustomNameVisible(true);
            } else if (entity.getTags().contains("hardmore_zombie_role_grenadier")) {
                entity.setCustomName(Component.literal("Zombie Grenadier").withStyle(ChatFormatting.DARK_RED));
                entity.setCustomNameVisible(true);
            }
        }
        entity.goalSelector.addGoal(5, new AutoPathBuilderBehavior<>(entity));
        entity.goalSelector.addGoal(2, new ZombieGroupBehavior<>(entity));
        entity.goalSelector.addGoal(1, new HealerZombieBehavior<>(entity));
        entity.goalSelector.addGoal(1, new CrafterZombieBehavior<>(entity));
        entity.goalSelector.addGoal(1, new DefenderZombieBehavior<>(entity));
        entity.goalSelector.addGoal(1, new GrenadierZombieBehavior<>(entity));
        entity.goalSelector.addGoal(1, new CommanderZombieBehavior<>(entity));
        entity.goalSelector.addGoal(1, new SwordMasterBehavior<>(entity));
        if (!entity.getTags().contains("hardmore_zombie_role_swordmaster")) entity.goalSelector.addGoal(1, new UseGunBehavior<>(entity, List.of(ModItems.MACHINGUN.get()), 60, 40, 70, 0, false));
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        SkillHandler skills = null;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : entity.goalSelector.getAvailableGoals()) if (wrappedGoal.getGoal() instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null && !MobUtility.hasSpecializedRole(entity)) {
            skills = new SkillHandler(entity, new Random(entity.getUUID().getMostSignificantBits()).nextInt(3, 50), 3);
            skills.loadFromNBT();
            entity.goalSelector.addGoal(1, skills);
            skills.register(new AddMobEffectSkill(entity, 40, 20, 0, new MobEffectInstance(ModEffects.adrenaline, 300, 4, true, true), List.of(ModEffects.adrenaline)));
            skills.register(new RotateAnyGrounds(entity, 90, 50, 20, 0, 4, 2.5, 200, 15, 5, 15));
            skills.register(new JumpToTarget(entity, 40, 10, -20, new JumpToTargetDelta(1.5, 10)));
            skills.register(new SummonDependent<>(entity, 30, 5, 20, 0, () -> new Creeper(EntityType.CREEPER, entity.level()), true));
        }
        if (!MobUtility.hasSpecializedRole(entity)) entity.goalSelector.addGoal(2, new MobEffectModifierByHealthDelta(entity, 0.5F, new MobEffectInstance(MobEffects.REGENERATION, 1, 2)));
    }

    public static void setupSkeleton(AbstractSkeleton entity, ServerLevel world, boolean loadedFromDisk) {
        MobUtility.giveGunIfLucky(entity, loadedFromDisk, ModItems.SNIPER, 0.5, 0.005F);
        if (!loadedFromDisk) {
            if (!MobUtility.hasSpecializedRole(entity) && world.random.nextDouble() < 0.15) entity.addTag("hardmore_skeleton_role_scout");
            if (entity.getTags().contains("hardmore_skeleton_role_scout")) {
                entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SPYGLASS));
                entity.setCustomName(Component.literal("Skeleton Scout").withStyle(ChatFormatting.YELLOW));
                entity.setCustomNameVisible(true);
                Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(80.0);
            } else if (!entity.getMainHandItem().is(ModItems.SNIPER.get()) && entity.getMainHandItem().is(Items.BOW)) {
                EnchantmentHelper.enchantItem(entity.getRandom(), entity.getMainHandItem(), 10 + entity.getRandom().nextInt(21), world.registryAccess(), Optional.empty());
            }
        }
        entity.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(entity, Villager.class, false));
        if (!entity.getTags().contains("hardmore_skeleton_role_scout")) {
            if (entity.getMainHandItem().is(ModItems.SNIPER.get())) {
                Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange * 2.0);
            } else {
                Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
            }
        }
        entity.goalSelector.addGoal(5, new AutoPathBuilderBehavior<>(entity));
        entity.goalSelector.addGoal(1, new ScoutSkeletonBehavior<>(entity));
        entity.goalSelector.addGoal(2, new SkeletonArcShotBehavior<>(entity));
        entity.goalSelector.addGoal(1, new RangedSniperAttackBehavior<>(entity, 1.0, 40, 300, 120F));
        SkillHandler skills = null;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : entity.goalSelector.getAvailableGoals()) if (wrappedGoal.getGoal() instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null && !MobUtility.hasSpecializedRole(entity)) {
            skills = new SkillHandler(entity, new Random(entity.getUUID().getMostSignificantBits()).nextInt(50, 150), 20);
            skills.loadFromNBT();
            entity.goalSelector.addGoal(1, skills);
            skills.register(new RandomJump(entity, 20, 5, 0, new JumpToTargetDelta(3, 15)));
            skills.register(new RotateAnyGrounds(entity, 20, 50, 20, 0, 4, 2, 200, 40, 10, 40));
            skills.register(new ArrowRain(entity, 20, 40, 0, new ArrowRainDelta(1.0F, 0.4, 30)));
        }
    }

    public static void setupSpider(Spider entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        SkillHandler skills = null;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : entity.goalSelector.getAvailableGoals()) if (wrappedGoal.getGoal() instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null && !MobUtility.hasSpecializedRole(entity)) {
            skills = new SkillHandler(entity, world.random.nextInt(20, 100), 10);
            skills.loadFromNBT();
            entity.goalSelector.addGoal(5, new AutoPathBuilderBehavior<>(entity));
            entity.goalSelector.addGoal(1, skills);
            skills.register(new SummonDependent<>(entity, 10, 5, 20, 0, () -> new CaveSpider(EntityType.CAVE_SPIDER, entity.level()), true));
            skills.register(new SpeedBoost(entity, 10, 50, 5, 0, new MobEffectDelta(10, 6)));
            skills.register(new JumpToTarget(entity, 70, 10, -20, new JumpToTargetDelta(1.5, 10)));
        }
    }

    public static void setupCreeper(Creeper entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        if (!MobUtility.hasSpecializedRole(entity)) {
            double roll = world.random.nextDouble();
            if (roll < 0.15) entity.addTag("hardmore_creeper_role_breacher");
            else if (roll < 0.25) entity.addTag("hardmore_creeper_role_nova");
            else if (roll < 0.30) entity.addTag("hardmore_creeper_role_overcharger");
            else if (roll < 0.35) entity.addTag("hardmore_creeper_role_smoker");
            else if (roll < 0.40) entity.addTag("hardmore_creeper_role_singularity");
        }
        if (entity.getTags().contains("hardmore_creeper_role_breacher")) { entity.setCustomName(Component.literal("Creeper Breacher").withStyle(ChatFormatting.RED)); entity.setCustomNameVisible(true); }
        else if (entity.getTags().contains("hardmore_creeper_role_nova")) { entity.setCustomName(Component.literal("Creeper Nova").withStyle(ChatFormatting.AQUA)); entity.setCustomNameVisible(true); }
        else if (entity.getTags().contains("hardmore_creeper_role_overcharger")) { entity.setCustomName(Component.literal("Creeper Overcharger").withStyle(ChatFormatting.GOLD)); entity.setCustomNameVisible(true); }
        else if (entity.getTags().contains("hardmore_creeper_role_smoker")) { entity.setCustomName(Component.literal("Creeper Smoker").withStyle(ChatFormatting.GRAY)); entity.setCustomNameVisible(true); }
        else if (entity.getTags().contains("hardmore_creeper_role_singularity")) { entity.setCustomName(Component.literal("Creeper Singularity").withStyle(ChatFormatting.DARK_PURPLE)); entity.setCustomNameVisible(true); }
        entity.goalSelector.addGoal(5, new AutoPathBuilderBehavior<>(entity));
        entity.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(entity, 1.0D, false));
        entity.goalSelector.addGoal(1, new BreacherCreeperBehavior<>(entity));
        entity.goalSelector.addGoal(1, new NovaCreeperBehavior<>(entity));
        entity.goalSelector.addGoal(1, new OverchargerCreeperBehavior<>(entity));
        entity.goalSelector.addGoal(1, new SmokerCreeperBehavior<>(entity));
        entity.goalSelector.addGoal(1, new SingularityCreeperBehavior<>(entity));
        SkillHandler skills = null;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : entity.goalSelector.getAvailableGoals()) if (wrappedGoal.getGoal() instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null) { skills = new SkillHandler(entity, world.random.nextInt(20, 120), 10); skills.loadFromNBT(); entity.goalSelector.addGoal(1, skills); }
        skills.register(new SummonDependent<>(entity, 30, 5, 20, 0, () -> new Creeper(EntityType.CREEPER, entity.level()), true));
        skills.register(new SpeedBoost(entity, 10, 30, 5, 0, new MobEffectDelta(10, 6)));
        skills.register(new RotateAnyGrounds(entity, 60, 50, 20, 0, 4, 2.0, 200, 40, 10, 40));
        skills.register(new FromTheShadow(entity, 20, 280, 0, new MobEffectDelta(300, 1)));
        skills.register(new JumpToTarget(entity, 40, 10, 0, new JumpToTargetDelta(1.4, 5)));
    }

    public static void setupWitch(Witch entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        entity.goalSelector.addGoal(5, new AutoPathBuilderBehavior<>(entity));
        SkillHandler skills = null;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : entity.goalSelector.getAvailableGoals()) if (wrappedGoal.getGoal() instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null && !MobUtility.hasSpecializedRole(entity)) {
            skills = new SkillHandler(entity, world.random.nextInt(40, 150), 5);
            skills.loadFromNBT();
            entity.goalSelector.addGoal(1, skills);
            skills.register(new AddMobEffectSkill(entity, 40, 20, 0, new MobEffectInstance(ModEffects.adrenaline, 300, 4, true, true), List.of(ModEffects.adrenaline)));
            skills.register(new RandomJump(entity, 50, 5, 0, new JumpToTargetDelta(2, 10)));
            skills.register(new TeleportAction(entity, 20, 60, 5, 0, new Teleport(entity, new SimpleParticleDelta(30, 0.3, Vec3.ZERO), new SimpleParticleDelta(30, 0.3, Vec3.ZERO), ParticleTypes.ENCHANT, ParticleTypes.PORTAL, 0, 0, 0)));
            skills.register(new SummonDependent<>(entity, 30, 5, 20, 0, () -> new Zombie(EntityType.ZOMBIE, entity.level()), true));
        }
    }

    public static void setupEnderMan(EnderMan entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        entity.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(entity, 1.0D, false));
        entity.goalSelector.addGoal(5, new AutoPathBuilderBehavior<>(entity));
        SkillHandler skills = null;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : entity.goalSelector.getAvailableGoals()) if (wrappedGoal.getGoal() instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null && !MobUtility.hasSpecializedRole(entity)) {
            skills = new SkillHandler(entity, world.random.nextInt(30, 120), 5);
            skills.loadFromNBT();
            entity.goalSelector.addGoal(1, skills);
            skills.register(new AddMobEffectSkill(entity, 40, 20, 0, new MobEffectInstance(ModEffects.adrenaline, 300, 4, true, true), List.of(ModEffects.adrenaline)));
            skills.register(new JumpToTarget(entity, 40, 10, 0, new JumpToTargetDelta(1.4, 5)));
            skills.register(new RotateAnyGrounds(entity, 60, 50, 20, 0, 4, 1.2, 200, 40, 10, 40));
        }
    }

    public static void setupPiglinBrute(PiglinBrute entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        entity.goalSelector.addGoal(5, new AutoPathBuilderBehavior<>(entity));
        SkillHandler skills = null;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrappedGoal : entity.goalSelector.getAvailableGoals()) if (wrappedGoal.getGoal() instanceof SkillHandler handler) { skills = handler; break; }
        if (skills == null && !MobUtility.hasSpecializedRole(entity)) {
            skills = new SkillHandler(entity, world.random.nextInt(30, 120), 20);
            skills.loadFromNBT();
            entity.goalSelector.addGoal(1, skills);
            skills.register(new AddMobEffectSkill(entity, 40, 20, 0, new MobEffectInstance(ModEffects.adrenaline, 300, 5, true, true), List.of(ModEffects.adrenaline)));
        }
    }

    public static void setupWither(WitherBoss entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 1, false, false));
        SkillHandler skills = new SkillHandler(entity, 60, 0);
        skills.loadFromNBT();
        TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler = new TaskHandler<>(true, new ActionTaskOption<>(() -> skills, () -> entity, entity::getTarget));
        skills.register(new ExplodeDash<>(entity, 40, 60, 0, -10, 10, 10, 4, handler));
        if (entity.getTags().contains("hardmore_astral_boss")) {
            skills.register(new HammerDown<>(entity, 60, 0, 0, handler));
            skills.register(new HeadBeamSkill<>(entity, 40, 50, 0, -10, 8.0F, 60, handler));
            skills.register(new AstralVoidPull<>(entity, 60.0, 0, -20, handler));
            skills.register(new AstralRuination<>(entity, 50.0, 0, -10, 100.0F, 10, handler));
        }
        entity.goalSelector.addGoal(1, new RandomTargetBehavior<>(entity, 100));
        entity.goalSelector.addGoal(1, skills);
        entity.goalSelector.addGoal(0, handler);
    }

    public static void setupEnderDragon(EnderDragon entity, ServerLevel world) {
        AttributeMap map = entity.getAttributes();
        if (map.hasAttribute(Attributes.MAX_HEALTH)) { map.getInstance(Attributes.MAX_HEALTH).setBaseValue(1000.0); entity.setHealth(1000.0F); }
        entity.setGlowingTag(true);
        if (map.hasAttribute(Attributes.ATTACK_DAMAGE)) map.getInstance(Attributes.ATTACK_DAMAGE).setBaseValue(20.0);
        if (map.hasAttribute(Attributes.FOLLOW_RANGE)) map.getInstance(Attributes.FOLLOW_RANGE).setBaseValue(128.0);
        if (map.hasAttribute(ModAttributes.EVASION_RATE)) map.getInstance(ModAttributes.EVASION_RATE).setBaseValue(10.0);
        if (map.hasAttribute(ModAttributes.LACERATION_RESISTANCE)) map.getInstance(ModAttributes.LACERATION_RESISTANCE).setBaseValue(50.0);
        if (map.hasAttribute(ModAttributes.WEAKNESS_RESISTANCE)) map.getInstance(ModAttributes.WEAKNESS_RESISTANCE).setBaseValue(50.0);
        if (map.hasAttribute(Attributes.SCALE)) map.getInstance(Attributes.SCALE).setBaseValue(2.0);
        entity.addEffect(new MobEffectInstance(ModEffects.adrenaline, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        SkillHandler skills = new SkillHandler(entity, 80, 0);
        skills.loadFromNBT();
        TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler = new TaskHandler<>(true, new ActionTaskOption<>(() -> skills, () -> entity, entity::getTarget));
        skills.register(new MeteorRain<>(entity, 100, 50, 50, 0, handler));
        skills.register(new Shockwave<>(entity, 40, 40, 0, 12.0, 12.0, handler));
        skills.register(new FlameCircle<>(entity, 40, 60, 0, 15.0, 10, handler));
        skills.register(new GravityWell<>(entity, 30, 80, 0, 15.0, 10.0, handler));
        skills.register(new DragonAbyssalSweep<>(entity, 45, 100, 50, 60.0, 4.0, handler));
        skills.register(new DragonHomingBarrage<>(entity, 40, 0, 20, handler));
        skills.register(new DragonCycloneBreath<>(entity, 40, 0, 10, handler));
        skills.register(new DragonAbyssalBeam(entity, 55, 60, 10, handler));
        skills.register(new DragonPointDiveBreath<>(entity, 40, 60, 10, handler));
        skills.register(new DragonCarpetFire<>(entity, 40, 60, 10, handler));
        skills.register(new DragonFatalisFlame(entity, 35, 100, 10, 300, 200, 700, 100, handler));
        skills.register(new CometSkill<>(entity, 45, 80, 10, handler));
        skills.register(new ProjectileShot<>(entity, 128.0, 40, 20, 10, new Progress(0, 5, 1), new Progress(0, 5, 1), () -> new org.plugin.hardmore.entities.projectiles.crystal.CrystalProjectile(world, entity), 2.5f, 1.0f, new SoundRecord(SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 1.0f, 1.5f), new ParticleSettings(ParticleTypes.PORTAL, 20, 0, 0, 0, 0.2)));
        skills.register(new SummonHealOrbSkill(entity, 30, 60, 0));
        skills.register(new EscatonJudgment<>(entity, 10, 100, 100, handler));
        skills.register(new ProjectileShot<>(entity, 128.0, 40, 1, 0, new Progress(0, 5, 1), new Progress(0, 5, 1), () -> new DragonFireball(EntityType.DRAGON_FIREBALL, world), 2.0f, 1.0f, new SoundRecord(SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 1.0f, 1.0f), new ParticleSettings(ParticleTypes.DRAGON_BREATH, 20, 0, 0, 0, 0.2)));
        entity.goalSelector.addGoal(1, new RandomTargetBehavior<>(entity, 100));
        entity.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(entity, Player.class, false));
        entity.goalSelector.addGoal(1, skills);
        entity.goalSelector.addGoal(0, handler);
    }

    public static void setupVex(Vex entity, ServerLevel world, boolean loadedFromDisk) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        MobUtility.giveGunIfLucky(entity, loadedFromDisk, ModItems.MACHINGUN, 0.4, 0.0F);
        entity.goalSelector.addGoal(1, new UseGunBehavior<>(entity, List.of(ModItems.MACHINGUN.get()), 60, 40, 70, 0, true));
    }

    public static void setupGhast(Ghast entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        entity.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(entity, Player.class, true));
        SkillHandler skills = new SkillHandler(entity, world.random.nextInt(10, 200), 10);
        skills.loadFromNBT();
        TaskHandler<ActionTaskOption<SkillHandler, Mob, LivingEntity>, TaskState> handler = new TaskHandler<>(true, new ActionTaskOption<>(() -> skills, () -> entity, entity::getTarget));
        skills.register(new ProjectileShot<>(entity, 100, 50, 5, 0, new Progress(0, 40, 1), new Progress(0, 0, 0), () -> new WitherSkull(EntityType.WITHER_SKULL, world), 1.3f, 3.5f, new SoundRecord(SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 4.0f, 1.2f), new ParticleSettings(ParticleTypes.SOUL, 30, 0, 0, 0, 0.5)));
        skills.register(new HeadBeamSkill<>(entity, 70, 30, 10, 0, 1.0F, 100, handler));
        entity.goalSelector.addGoal(1, skills);
    }

    public static void setupBlaze(Blaze entity, ServerLevel world) {
        Objects.requireNonNull(entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
        SkillHandler skills = new SkillHandler(entity, world.random.nextInt(10, 200), 10);
        skills.loadFromNBT();
        skills.register(new SummonDependent<>(entity, 30, 5, 20, 0, () -> new Shulker(EntityType.SHULKER, world), true));
        skills.register(new ProjectileShot<>(entity, 100, 50, 5, 0, new Progress(0, 100, 1), new Progress(0, 0, 0), () -> new SmallFireball(EntityType.SMALL_FIREBALL, world), 1.2f, 12f, new SoundRecord(SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0f, 1.1f), new ParticleSettings(ParticleTypes.FLAME, 20, 0, 0, 0, 0.3)));
        entity.goalSelector.addGoal(1, skills);
    }

    public static void resetBoss(Mob entity) {
        entity.getTags().removeIf(tag -> tag.startsWith("hardmore_boss_level_") || tag.equals("hardmore_strengthened"));
        BossHandler.removeBossBar(entity.getUUID());
        entity.goalSelector.getAvailableGoals().removeIf(goal -> goal.getGoal() instanceof SkillHandler || goal.getGoal() instanceof TaskHandler);
        
        AttributeMap attributes = entity.getAttributes();
        if (attributes.hasAttribute(Attributes.MAX_HEALTH)) {
            var instance = attributes.getInstance(Attributes.MAX_HEALTH);
            if (instance != null) {
                instance.removeModifier(BOSS_HP_MODIFIER);
                if (entity.getHealth() > entity.getMaxHealth()) {
                    entity.setHealth(entity.getMaxHealth());
                }
            }
        }
        if (attributes.hasAttribute(Attributes.ATTACK_DAMAGE)) {
            var instance = attributes.getInstance(Attributes.ATTACK_DAMAGE);
            if (instance != null) instance.removeModifier(BOSS_DAMAGE_MODIFIER);
        }
        if (attributes.hasAttribute(Attributes.MOVEMENT_SPEED)) {
            var instance = attributes.getInstance(Attributes.MOVEMENT_SPEED);
            if (instance != null) instance.removeModifier(BOSS_SPEED_MODIFIER);
        }
        if (attributes.hasAttribute(Attributes.SCALE)) {
            var instance = attributes.getInstance(Attributes.SCALE);
            if (instance != null) instance.removeModifier(BOSS_SCALE_MODIFIER);
        }

        entity.setGlowingTag(false);
        entity.setCustomName(null);
        entity.setCustomNameVisible(false);
    }

    private static void spawnRandomHardShulkerBullet(ShulkerBullet vanillaBullet, ServerLevel world) {
        spawnRandomHardShulkerBullet(world, vanillaBullet.getOwner(), ((IShulkerBullet) vanillaBullet).hardmore$getTarget(), vanillaBullet.position(), vanillaBullet.getDeltaMovement());
    }

    private static void spawnRandomHardShulkerBullet(ServerLevel world, Entity owner, Entity target, Vec3 pos, Vec3 motion) {
        HardShulkerBullet hardBullet = new HardShulkerBullet(ModEntities.HARD_SHULKER_BULLET.get(), world);
        hardBullet.setPos(pos.x, pos.y, pos.z);
        hardBullet.setOwner(owner);
        hardBullet.setTarget(target);
        
        HardShulkerBullet.Type[] types = HardShulkerBullet.Type.values();
        HardShulkerBullet.Type selectedType;
        do {
            selectedType = types[world.random.nextInt(types.length)];
        } while (selectedType == HardShulkerBullet.Type.NORMAL);
        
        hardBullet.setBulletType(selectedType);

        Vec3 finalMotion = motion;
        if (finalMotion.lengthSqr() < 0.01 && target != null) {
            finalMotion = target.getEyePosition().subtract(pos).normalize().scale(0.4);
        } else if (finalMotion.lengthSqr() > 0) {
            finalMotion = finalMotion.normalize().scale(0.4);
        } else {
            finalMotion = new Vec3(0, 0.4, 0);
        }

        hardBullet.setDeltaMovement(finalMotion);
        world.addFreshEntity(hardBullet);
        
        // Play shoot sound for every bullet generated
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SHULKER_SHOOT, SoundSource.HOSTILE, 1.0F, 1.0F);

        // 50% chance for an extra bullet (Recursive with 3-tick delay)
        if (world.random.nextFloat() < 0.5F) {
            final Vec3 fMotion = finalMotion;
            DELAYED_TASKS.add(new DelayedTask(3, () -> spawnRandomHardShulkerBullet(world, owner, target, pos, fMotion)));
        }
    }
}
