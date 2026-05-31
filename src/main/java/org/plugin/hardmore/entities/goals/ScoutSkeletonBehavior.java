package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;




import net.minecraft.world.entity.ai.attributes.Attributes;
import org.plugin.hardmore.Config;
import java.util.Objects;

public class ScoutSkeletonBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private int spyglassTick;
    private int spyglassActiveTimer; // Added: duration for spyglass use
    private int alertCooldown;
    private int patrolTick;
    private int alarmTimer;
    private boolean isBlowingHorn;

    public ScoutSkeletonBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.entity.getTags().contains("hardmore_skeleton_role_scout");
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        LivingEntity target = this.entity.getTarget();
        if (target == null || !target.isAlive()) {
            this.isBlowingHorn = false;
            this.alarmTimer = 0;
            
            // Revert follow range if spyglass is not active
            if (this.spyglassActiveTimer > 0) {
                this.spyglassActiveTimer--;
                if (this.spyglassActiveTimer == 0) {
                    Objects.requireNonNull(this.entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
                }
            }

            // Scout patrol behavior
            if (--this.patrolTick <= 0) {
                this.patrolTick = 200 + this.entity.getRandom().nextInt(200); // 10-20 seconds
                
                // Find nearest player (Scout has inherently high search range for navigation)
                net.minecraft.world.entity.player.Player nearestPlayer = this.entity.level().getNearestPlayer(entity, 128.0);
                if (nearestPlayer != null) {
                    // Calculate random point around player (50x50 area)
                    double targetX = nearestPlayer.getX() + (this.entity.getRandom().nextDouble() - 0.5) * 50.0;
                    double targetZ = nearestPlayer.getZ() + (this.entity.getRandom().nextDouble() - 0.5) * 50.0;
                    BlockPos targetPos = this.entity.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos((int)targetX, 0, (int)targetZ));
                    
                    // Move to scout location
                    this.entity.getNavigation().moveTo(targetPos.getX(), targetPos.getY(), targetPos.getZ(), 1.0);
                }
            }

            // No target: spyglass search motion
            if (--this.spyglassTick <= 0) {
                this.performSpyglassMotion(entity);
                this.spyglassTick = 100 + this.entity.getRandom().nextInt(200);
            }
        } else {
            // Target found - make sure to reset range if they were peaking
            if (this.spyglassActiveTimer > 0) {
                this.spyglassActiveTimer = 0;
                Objects.requireNonNull(this.entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
            }

            if (this.isBlowingHorn) {
                if (--this.alarmTimer <= 0) {
                    this.executeSummon(level, entity, target);
                    this.isBlowingHorn = false;
                    this.alertCooldown = 400; // 20 second cooldown
                }
            } else {
                if (--this.alertCooldown <= 0) {
                    this.startHorn(level, entity, target);
                }
            }
            
            // Keep distance (even while blowing horn)
            if (this.entity.distanceToSqr(target) < 225.0) {
                this.entity.getNavigation().moveTo(this.entity.getX() + (this.entity.getX() - target.getX()), 
                                              this.entity.getY(), 
                                              this.entity.getZ() + (this.entity.getZ() - target.getZ()), 1.2);
            }
            this.entity.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }

    @Override
    public void stop() {
        if (this.spyglassActiveTimer > 0) {
            Objects.requireNonNull(this.entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(Config.defaultDetectionRange);
            this.spyglassActiveTimer = 0;
        }
    }

    private void performSpyglassMotion(E entity) {
        this.entity.swing(InteractionHand.MAIN_HAND);
        this.entity.level().playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.HOSTILE, 1.0f, 1.0f);
        
        // Boost detection range during "looking" phase
        Objects.requireNonNull(this.entity.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(100.0);
        this.spyglassActiveTimer = 80; // Peak for 4 seconds
    }

    private void startHorn(ServerLevel level, E entity, LivingEntity target) {
        this.isBlowingHorn = true;
        this.alarmTimer = 60; // Blow horn for 3 seconds
        
        // Alarm sound and particles
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0f, 0.5f);
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(), SoundSource.HOSTILE, 2.0f, 0.7f);
        level.sendParticles(ParticleTypes.FLASH, this.entity.getX(), this.entity.getY() + 2.0, this.entity.getZ(), 5, 0.1, 0.1, 0.1, 0.0);
        level.sendParticles(ParticleTypes.NOTE, this.entity.getX(), this.entity.getY() + 2.0, this.entity.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
        
        this.entity.swing(InteractionHand.MAIN_HAND); // Horn blowing motion

        // Action bar warning for player
        if (target instanceof net.minecraft.world.entity.player.Player player) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("§c§l[!] スケルトンスカウトに見つかりました!!").withStyle(net.minecraft.ChatFormatting.RED), true);
        } else {
            // Warn nearby players if target is not a player
            List<net.minecraft.world.entity.player.Player> nearbyPlayers = level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, this.entity.getBoundingBox().inflate(30.0));
            for (net.minecraft.world.entity.player.Player p : nearbyPlayers) {
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("§e§l[!] 近くでスケルトンスカウトの笛が聞こえる...").withStyle(net.minecraft.ChatFormatting.YELLOW), true);
            }
        }
    }

    private void executeSummon(ServerLevel level, E entity, LivingEntity target) {
        // 1. Summon nearby allies as expedition force
        List<Mob> allies = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(60.0),
            e -> e instanceof Enemy && e != entity && e.isAlive());
        
        for (Mob ally : allies) {
            ally.setTarget(target);
            
            ally.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 200, 0));
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, ally.getX(), ally.getY() + 1.5, ally.getZ(), 1, 0, 0, 0, 0);
        }

        // 2. Summon new expedition force near scout
        int reinforcements = 4 + level.random.nextInt(3);
        for (int i = 0; i < reinforcements; i++) {
            double angle = i * Math.PI * 2 / reinforcements;
            double rx = Math.cos(angle) * 3.0;
            double rz = Math.sin(angle) * 3.0;
            BlockPos spawnPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, this.entity.blockPosition().offset((int)rx, 0, (int)rz));
            
            Mob reinforcement;
            double roll = level.random.nextDouble();
            if (roll < 0.4) reinforcement = new Skeleton(EntityType.SKELETON, level);
            else if (roll < 0.7) reinforcement = new Zombie(EntityType.ZOMBIE, level);
            else reinforcement = new net.minecraft.world.entity.monster.Creeper(EntityType.CREEPER, level);
            
            reinforcement.setPos(spawnPos.getX(), spawnPos.getY(), spawnPos.getZ());
            reinforcement.addTag("MOB_SUMMONED");
            reinforcement.addTag("hardmore_expedition_force");

            if (reinforcement instanceof Skeleton) {
                reinforcement.addTag("hardmore_skeleton_role_summoned");
                reinforcement.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            }

            GoalSelector selector = reinforcement.goalSelector;
            selector.addGoal(1, new ForceTargetBehavior<>(reinforcement,target));
            
            reinforcement.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100, 1));
            
            level.addFreshEntity(reinforcement);
            level.sendParticles(ParticleTypes.CLOUD, spawnPos.getX(), spawnPos.getY() + 0.5, spawnPos.getZ(), 15, 0.2, 0.2, 0.2, 0.05);
        }
        
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.0f, 0.5f);
    }
}