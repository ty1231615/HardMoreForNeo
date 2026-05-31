package org.plugin.hardmore.player;

import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.network.packet.PlayerAnimPacket;
import org.plugin.hardmore.network.packet.SlashEffectPacket;

import java.util.List;
import java.util.function.Consumer;

public abstract class AbstractActionTask implements PlayerActionManager.IPlayerTask {
    protected final ServerPlayer player;
    protected int ticks = 0;
    protected int comboCount = 0;
    protected boolean finished = false;
    protected boolean active = true; // True while the actual move is happening
    protected int derivationTicks = 0;

    // Constants
    protected static final int DERIVATION_WINDOW = 7;
    protected static final float COMBO_DAMAGE_BONUS = 0.05f;
    protected static final double DEFAULT_RANGE = 64.0;
    protected static final String LAST_SLASH_TARGET_KEY = "hardmore_last_slash_target";

    public AbstractActionTask(ServerPlayer player) {
        this.player = player;
    }

    public void setComboCount(int comboCount) {
        this.comboCount = comboCount;
    }

    public int getComboCount() {
        return comboCount;
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public boolean canStart() {
        return player.getMainHandItem().getItem() instanceof SwordItem;
    }

    @Override
    public void tick() {
        if (!(player.getMainHandItem().getItem() instanceof SwordItem)) {
            finished = true;
            return;
        }

        if (active) {
            tickAction();
        } else {
            // コンボに応じて受付時間を延長するか、あるいは次の技へ移行しやすくする
            // ここでは受付終了までの時間をカウント
            derivationTicks++;
            if (derivationTicks > getAdjustedDerivationWindow()) {
                finished = true;
            }
        }
    }

    /**
     * コンボ数に応じた速度倍率を取得します。
     * 1コンボにつき1%速くなり、最大20%まで加速します。
     */
    protected float getActionSpeedModifier() {
        return 1.0f + Math.min(0.50f, comboCount * 0.01f);
    }

    /**
     * コンボに応じて調整された派生受付時間を取得します。
     */
    protected int getAdjustedDerivationWindow() {
        int window = DERIVATION_WINDOW;
        
        if (player.level() instanceof ServerLevel level) {
            var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
            var comboKeepEnchantment = registry.getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "combo_keep")));
            
            if (comboKeepEnchantment.isPresent()) {
                window += player.getMainHandItem().getEnchantmentLevel(comboKeepEnchantment.get());
            }
        }
        
        return window;
    }

    /**
     * 指定された基本ティック数を、現在のコンボ速度に基づいて調整します。
     */
    protected int getAdjustedTicks(int baseTicks) {
        return Math.max(1, Math.round(baseTicks / getActionSpeedModifier()));
    }

    /**
     * The core logic of the action. Call completeAction() when the move is done
     * to enter the derivation window.
     */
    protected abstract void tickAction();

    /**
     * Marks the action as physically completed and starts the derivation window.
     */
    protected void completeAction() {
        this.active = false;
    }

    /**
     * Checks if this task is considered a chain attack (additional attack).
     */
    public boolean isChainAttack() {
        return false;
    }

    /**
     * Checks if this task is currently in its derivation window.
     */
    public boolean isInDerivationWindow() {
        return !active && derivationTicks <= getAdjustedDerivationWindow();
    }

    /**
     * Attempt to perform a chain attack (follow-up) while this task is still active.
     * @param actionId The requested action ID
     * @return The new task if the chain attack is triggered, null otherwise.
     */
    public AbstractActionTask tryChainAttack(int actionId) {
        return null;
    }

    /**
     * Attempt to derive to a new action from this one.
     * @param actionId The requested action ID (e.g., 1 for Yokogiri)
     * @return The new task if derivation is successful, null otherwise.
     */
    public abstract AbstractActionTask tryDerive(int actionId);

    /**
     * Returns the damage multiplier for this task.
     * @return The damage multiplier.
     */
    public abstract float getDamageMultiplier();

    @Override
    public boolean isFinished() {
        return finished;
    }

    /**
     * Returns the message to display on the action bar for this task.
     * @return The message, or null if no message should be shown.
     */
    public String getActionBarMessage() {
        if (active) {
            AbstractActionTask chain = tryChainAttack(SwordAction.PARRY.getId());
            if (chain != null) {
                return String.format("§e[Action] §fNext Chain Attack §7(x%.1f)", chain.getDamageMultiplier());
            }
        } else if (isInDerivationWindow()) {
            AbstractActionTask derived = tryDerive(SwordAction.TATEGIRI.getId());
            if (derived != null) {
                if (derived instanceof BackslashTask) {
                    if (derived.canStart()) {
                        return String.format("§b[Right-Click] §fBackslash §7(x%.1f)", derived.getDamageMultiplier());
                    }
                } else {
                    return String.format("§b[Right-Click] §fFollow-up §7(x%.1f)", derived.getDamageMultiplier());
                }
            }
        }
        return null;
    }

    // --- Utility Methods ---

    protected void syncVelocity() {
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }

    /**
     * Gets the current damage bonus per combo count, taking enchantments into account.
     */
    public float getComboDamageBonus() {
        if (!(player.level() instanceof ServerLevel level)) return COMBO_DAMAGE_BONUS;

        var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var comboBoostEnchantment = registry.getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "combo_boost")));

        int boostLevel = 0;
        if (comboBoostEnchantment.isPresent()) {
            boostLevel = player.getMainHandItem().getEnchantmentLevel(comboBoostEnchantment.get());
        }

        // ベース 5% + 1レベルにつき 1%
        return COMBO_DAMAGE_BONUS + (boostLevel * 0.01f);
    }

    protected void applyDamage(Entity target, float damageMultiplier) {
        if (!(player.level() instanceof ServerLevel level)) return;

        float currentComboBonus = getComboDamageBonus();

        float baseDamage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float damage = baseDamage * damageMultiplier * (1.0f + (comboCount * currentComboBonus));

        float finalDamage = net.minecraft.world.item.enchantment.EnchantmentHelper.modifyDamage(
                level, player.getMainHandItem(), target, level.damageSources().playerAttack(player), damage);
        
        target.hurt(level.damageSources().playerAttack(player), finalDamage);
        net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffects(
                level, target, level.damageSources().playerAttack(player));
    }

    protected void performAreaAttack(AABB area, float damageMultiplier, Consumer<Entity> onHit) {
        if (!(player.level() instanceof ServerLevel level)) return;

        List<Entity> targets = level.getEntities(player, area, e -> e instanceof LivingEntity || e instanceof org.plugin.hardmore.entities.projectiles.HardShulkerBullet);
        for (Entity target : targets) {
            applyDamage(target, damageMultiplier);
            if (onHit != null) {
                onHit.accept(target);
            }
        }
    }

    protected void sendAnimation(String animName) {
        if (!(player.level() instanceof ServerLevel level)) return;
        PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY(), player.getZ(), DEFAULT_RANGE,
                new PlayerAnimPacket(player.getId(), animName));
    }

    protected void sendSlashEffect(double x, double y, double z, float yRot, float xRot, int type) {
        if (!(player.level() instanceof ServerLevel level)) return;
        PacketDistributor.sendToPlayersNear(level, null, x, y, z, DEFAULT_RANGE,
                new SlashEffectPacket(x, y, z, yRot, xRot, type));
    }

    protected void playSound(SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                sound, SoundSource.PLAYERS, volume, pitch);
    }
}
