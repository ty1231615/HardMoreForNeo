package org.plugin.hardmore.entities.goals;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.plugin.hardmore.utility.TemporaryBlockManager;

/**
 * CrafterZombieBehavior: AI for Crafter Zombie (Converted to Goal)
 * Handles two distinct actions: Upgrading allies or creating spawners.
 */
public class CrafterZombieBehavior<E extends Mob> extends Goal {
    
    private enum ActionType {
        UPGRADE,
        SPAWNER
    }

    protected final E entity;
    private int craftingTicks;
    private BlockPos tablePos;
    private int cooldown = 100;
    private ActionType currentAction;

    public CrafterZombieBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.entity.getTags().contains("hardmore_zombie_role_crafter")) return false;
        if (--this.cooldown > 0) return false;

        ServerLevel level = (ServerLevel) this.entity.level();
        
        // 1. Check for Upgrade candidates
        List<Mob> upgradeCandidates = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(8.0),
            e -> e instanceof Enemy && e != entity && canUpgrade(e));

        // 2. Check for Spawner conditions (Players nearby)
        List<Player> players = level.getEntitiesOfClass(Player.class, this.entity.getBoundingBox().inflate(12.0));

        if (!upgradeCandidates.isEmpty() && !players.isEmpty()) {
            // Both possible: 60% Upgrade, 40% Spawner
            this.currentAction = level.getRandom().nextFloat() < 0.6f ? ActionType.UPGRADE : ActionType.SPAWNER;
            return true;
        } else if (!upgradeCandidates.isEmpty()) {
            this.currentAction = ActionType.UPGRADE;
            return true;
        } else if (!players.isEmpty()) {
            this.currentAction = ActionType.SPAWNER;
            return true;
        }

        return false;
    }

    private boolean canUpgrade(Mob ally) {
        ItemStack chest = ally.getItemBySlot(EquipmentSlot.CHEST);
        return chest.isEmpty() || !chest.is(Items.NETHERITE_CHESTPLATE) || !chest.isEnchanted();
    }

    @Override
    public void start() {
        ServerLevel level = (ServerLevel) this.entity.level();
        this.tablePos = this.entity.blockPosition();
        this.craftingTicks = currentAction == ActionType.SPAWNER ? 240 : 180; // Spawner takes longer
        this.entity.getNavigation().stop();
        
        // Visual indicator: Spawner uses a Crying Obsidian for crafting if you want, 
        // but let's keep it simple with Crafting Table for both but different sound.
        level.setBlockAndUpdate(this.tablePos, Blocks.CRAFTING_TABLE.defaultBlockState());
        level.playSound(null, tablePos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
        
        if (currentAction == ActionType.SPAWNER) {
            level.playSound(null, tablePos, SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 0.5f, 2.0f);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return this.craftingTicks > 0 && this.entity.isAlive();
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (this.tablePos == null) return;

        this.entity.getLookControl().setLookAt(tablePos.getX() + 0.5, tablePos.getY(), tablePos.getZ() + 0.5);

        if (--this.craftingTicks % 10 == 0) {
            level.playSound(null, tablePos, SoundEvents.VILLAGER_WORK_TOOLSMITH, SoundSource.BLOCKS, 0.5f, 1.0f);
            
            // Distinct particles for each action
            if (currentAction == ActionType.SPAWNER) {
                level.sendParticles(ParticleTypes.FLAME, tablePos.getX() + 0.5, tablePos.getY() + 1.0, tablePos.getZ() + 0.5, 5, 0.2, 0.2, 0.2, 0.05);
                level.sendParticles(ParticleTypes.SMOKE, tablePos.getX() + 0.5, tablePos.getY() + 0.8, tablePos.getZ() + 0.5, 3, 0.1, 0.1, 0.1, 0.02);
            } else {
                level.sendParticles(ParticleTypes.CRIT, tablePos.getX() + 0.5, tablePos.getY() + 1.0, tablePos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.1);
            }
        }

        if (this.craftingTicks <= 0) {
            this.finishCrafting(level, entity);
        }
    }

    private void finishCrafting(ServerLevel level, E entity) {
        if (level.getBlockState(this.tablePos).is(Blocks.CRAFTING_TABLE)) {
            level.setBlockAndUpdate(this.tablePos, Blocks.AIR.defaultBlockState());
            level.playSound(null, tablePos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
        }

        if (currentAction == ActionType.SPAWNER) {
            performSpawnerAction(level);
        } else {
            performUpgradeAction(level);
        }
        
        this.cooldown = 300 + level.getRandom().nextInt(200);
    }

    private void performSpawnerAction(ServerLevel level) {
        // モンスター生成装置（スポナー）を作成
        level.setBlockAndUpdate(this.tablePos, Blocks.SPAWNER.defaultBlockState());
        BlockEntity be = level.getBlockEntity(this.tablePos);
        if (be instanceof SpawnerBlockEntity spawner) {
            // 近い方のプレイヤーを狙うようなゾンビを出す（デフォルト）
            spawner.getSpawner().setEntityId(EntityType.ZOMBIE, level, level.getRandom(), this.tablePos);
        }
        // 30秒後に消滅するように登録
        TemporaryBlockManager.register(level, this.tablePos, 600);
        
        level.playSound(null, tablePos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0f, 0.8f);
        level.sendParticles(ParticleTypes.EXPLOSION, tablePos.getX() + 0.5, tablePos.getY() + 0.5, tablePos.getZ() + 0.5, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, tablePos.getX() + 0.5, tablePos.getY() + 0.5, tablePos.getZ() + 0.5, 20, 0.5, 0.5, 0.5, 0.05);
    }

    private void performUpgradeAction(ServerLevel level) {
        List<Mob> allies = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(8.0),
            e -> e instanceof Enemy && e != entity && e.isAlive());

        for (Mob ally : allies) {
            upgradeEquipment(level, ally);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, ally.getX(), ally.getY() + 1.0, ally.getZ(), 10, 0.5, 0.5, 0.5, 0.2);
        }
        level.playSound(null, this.entity.getX(), this.entity.getY(), this.entity.getZ(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.HOSTILE, 1.0f, 1.0f);
    }

    private void upgradeEquipment(ServerLevel level, Mob ally) {
        ItemStack chest = ally.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty()) {
            setTier(level, ally, Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS, Items.IRON_SWORD);
        } else if (chest.is(Items.CHAINMAIL_CHESTPLATE)) {
            setTier(level, ally, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_AXE);
        } else if (chest.is(Items.IRON_CHESTPLATE)) {
            setTier(level, ally, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD);
        } else if (chest.is(Items.DIAMOND_CHESTPLATE)) {
            setTier(level, ally, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_AXE);
        } else {
            enchantAll(level, ally);
        }
    }

    private void setTier(ServerLevel level, Mob ally, net.minecraft.world.item.Item h, net.minecraft.world.item.Item c, net.minecraft.world.item.Item l, net.minecraft.world.item.Item b, net.minecraft.world.item.Item w) {
        ally.setItemSlot(EquipmentSlot.HEAD, new ItemStack(h));
        ally.setItemSlot(EquipmentSlot.CHEST, new ItemStack(c));
        ally.setItemSlot(EquipmentSlot.LEGS, new ItemStack(l));
        ally.setItemSlot(EquipmentSlot.FEET, new ItemStack(b));
        if (ally.getMainHandItem().isEmpty() || ally.getMainHandItem().getItem() instanceof net.minecraft.world.item.TieredItem) {
            ally.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(w));
        }
        if (ally.getRandom().nextFloat() < 0.3f) enchantAll(level, ally);
    }

    private void enchantAll(ServerLevel level, Mob ally) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = ally.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.isEnchantable()) {
                EnchantmentHelper.enchantItem(ally.getRandom(), stack, 15 + ally.getRandom().nextInt(15), level.registryAccess(), Optional.empty());
            }
        }
    }

    @Override
    public void stop() {
        ServerLevel level = (ServerLevel) this.entity.level();
        this.craftingTicks = 0;
        if (this.tablePos != null) {
             if (level.getBlockState(this.tablePos).is(Blocks.CRAFTING_TABLE)) {
                level.setBlockAndUpdate(this.tablePos, Blocks.AIR.defaultBlockState());
            }
        }
        this.tablePos = null;
    }
}