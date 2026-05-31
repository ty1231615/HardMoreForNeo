package org.plugin.hardmore.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

public class YokogiriTask extends AbstractActionTask {
    private static final int ATTACK_TICK = 1;
    private static final int TOTAL_ACTION_TICKS = 10;
    private static final float DAMAGE_MULTIPLIER = 0.7f;
    private static final float DASH_SPEED = 0.5f;
    private static final float KNOCKBACK_STRENGTH = 0.6f;

    public YokogiriTask(ServerPlayer player) {
        super(player);
    }

    @Override
    public void start() {
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.2F);
        sendAnimation("yokogiri");
    }

    @Override
    protected void tickAction() {
        ticks++;
        if (ticks == ATTACK_TICK) {
            performYokogiri();
        } else if (ticks >= getAdjustedTicks(TOTAL_ACTION_TICKS)) {
            completeAction();
        }
    }

    private void performYokogiri() {
        Vec3 pos = player.position();
        Vec3 look = player.getLookAngle();
        
        // Horizontal dash
        Vec3 dash = look.multiply(1, 0, 1).normalize().scale(DASH_SPEED);
        player.setDeltaMovement(dash.x, 0, dash.z);
        player.hurtMarked = true;
        syncVelocity();

        // Wide horizontal area
        AABB area = player.getBoundingBox().inflate(3.0, 1.5, 3.0);
        
        performAreaAttack(area, DAMAGE_MULTIPLIER, target -> {
            // Save the closest target for Backslash derivation
            // Note: This logic is slightly different from original because it runs for every target
            // but the original also saved it in a way that the last one would win, 
            // except it used a stream to find the min. 
            // I'll keep the min finding logic outside or adapt it.
        });

        // Re-implementing the min finding to preserve exact behavior
        player.level().getEntities(player, area, e -> e instanceof LivingEntity).stream()
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
            .ifPresent(target -> player.getPersistentData().putInt(LAST_SLASH_TARGET_KEY, target.getId()));

        // Apply knockback to all targets
        player.level().getEntities(player, area, e -> e instanceof LivingEntity).forEach(target -> {
            if (target instanceof LivingEntity living) {
                Vec3 kb = living.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(KNOCKBACK_STRENGTH);
                living.setDeltaMovement(kb.x, 0.4, kb.z);
                living.hurtMarked = true;
            }
        });

        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 1.2F);
        sendSlashEffect(pos.x, pos.y + 1.2, pos.z, player.getYRot(), 0, 1);
    }

    @Override
    public float getDamageMultiplier() {
        return DAMAGE_MULTIPLIER;
    }

    @Override
    public AbstractActionTask tryChainAttack(int actionId) {
        if (ticks < 2) return null; 
        SwordAction action = SwordAction.fromId(actionId);
        if (action == SwordAction.YOKOGIRI || action == SwordAction.TATEGIRI || action == SwordAction.PARRY) {
            YokogiriChainTask next = new YokogiriChainTask(player, 1);
            if (next.canStart()) {
                return next;
            }
        }
        return null;
    }

    @Override
    public AbstractActionTask tryDerive(int actionId) {
        SwordAction action = SwordAction.fromId(actionId);
        if (action == SwordAction.PARRY) {
            return new ParryTask(player, this);
        }
        if (action == SwordAction.TATEGIRI) { // Right-click (represented as TATEGIRI/0 in original)
            BackslashTask next = new BackslashTask(player);
            if (next.canStart()) {
                return next;
            }
            return new TategiriTask(player);
        } else if (action == SwordAction.YOKOGIRI) { // Action key while sprinting/dashing
            return new RushTask(player);
        }
        return null;
    }

    @Override
    public String getActionBarMessage() {
        if (isInDerivationWindow()) {
            StringBuilder message = new StringBuilder();
            
            AbstractActionTask backslash = tryDerive(SwordAction.TATEGIRI.getId());
            if (backslash instanceof BackslashTask && backslash.canStart()) {
                message.append(String.format("§b[Right-Click] §fBackslash §7(x%.1f)", backslash.getDamageMultiplier()));
            }

            if (player.isSprinting()) {
                AbstractActionTask rush = tryDerive(SwordAction.YOKOGIRI.getId());
                if (rush instanceof RushTask) {
                    if (message.length() > 0) message.append(" ");
                    message.append(String.format("§e[Action] §fRush §7(x%.1f)", rush.getDamageMultiplier()));
                }
            }
            return message.toString();
        }
        return super.getActionBarMessage();
    }
}
