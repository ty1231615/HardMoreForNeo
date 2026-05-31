package org.plugin.hardmore.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RushTask extends AbstractActionTask {
    // Phase timings (Adjusted based on description)
    private static final int PHASE1_ATTACK_TICK = 5;  // Rotating slash
    private static final int PHASE2_ATTACK_TICK = 12; // Normal slash
    private static final int PHASE3_START_TICK = 18;  // Leap start
    private static final int PHASE3_ATTACK_TICK = 22; // Downward strike
    private static final int TOTAL_ACTION_TICKS = 30;

    private static final float PHASE1_DAMAGE = 0.8f;
    private static final float PHASE2_DAMAGE = 0.9f;
    private static final float PHASE3_DAMAGE = 3.5f;
    
    private static final float DASH_SPEED = 0.6f;

    public RushTask(ServerPlayer player) {
        super(player);
    }

    @Override
    public void start() {
        sendAnimation("yokogiri"); // Phase 1 animation
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.5F);
    }

    @Override
    protected void tickAction() {
        ticks++;

        // Phase 1: Rotating Slash with Dash
        if (ticks < PHASE2_ATTACK_TICK) {
            Vec3 dash = player.getLookAngle().multiply(1, 0, 1).normalize().scale(DASH_SPEED);
            player.setDeltaMovement(dash.x, player.getDeltaMovement().y, dash.z);
            player.hurtMarked = true;
            syncVelocity();
        }

        if (ticks == PHASE1_ATTACK_TICK) {
            performRotatingSlash();
        } else if (ticks == PHASE2_ATTACK_TICK) {
            sendAnimation("yokogiri"); // Restart animation for Phase 2
            performNormalSlash();
        } else if (ticks == PHASE3_START_TICK) {
            // Jump up for final strike
            player.setDeltaMovement(0, 0.8, 0);
            player.hurtMarked = true;
            syncVelocity();
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
            sendAnimation("tategiri"); // Vertical strike animation
        } else if (ticks == PHASE3_ATTACK_TICK) {
            performDownwardStrike();
        } else if (ticks >= TOTAL_ACTION_TICKS) {
            completeAction();
        }
    }

    private void performRotatingSlash() {
        Vec3 pos = player.position();
        AABB area = player.getBoundingBox().inflate(3.0, 1.0, 3.0);
        
        performAreaAttack(area, PHASE1_DAMAGE, null);
        
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 1.2F);
        // Spin effect (Type 1 horizontal)
        sendSlashEffect(pos.x, pos.y + 1.0, pos.z, player.getYRot(), 0, 1);
    }

    private void performNormalSlash() {
        Vec3 pos = player.position();
        Vec3 attackPos = pos.add(player.getLookAngle().scale(1.5));
        AABB area = new AABB(attackPos.subtract(2, 1, 2), attackPos.add(2, 1, 2));
        
        performAreaAttack(area, PHASE2_DAMAGE, null);
        
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 1.0F);
        // Normal slash (Type 1)
        sendSlashEffect(pos.x, pos.y + 1.2, pos.z, player.getYRot(), 0, 1);
    }

    private void performDownwardStrike() {
        // Slam down
        player.setDeltaMovement(0, -1.5, 0);
        player.hurtMarked = true;
        syncVelocity();
        
        Vec3 pos = player.position();
        Vec3 attackPos = pos.add(player.getLookAngle().scale(1.5));
        AABB area = new AABB(attackPos.subtract(2, 2, 2), attackPos.add(2, 2, 2));
        
        // Signal DefeatSystemManager to ignore toughness resistance and EntityPatchHandler to immune fall damage
        player.getPersistentData().putBoolean("hardmore_ignore_toughness_resistance", true);
        
        performAreaAttack(area, PHASE3_DAMAGE, null);
        
        player.getPersistentData().remove("hardmore_ignore_toughness_resistance");
        // Note: fall immunity is removed in EntityPatchHandler upon use
        
        playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.5F, 0.7F);
        // Diagonal downward strike (45 pitch, Type 0 vertical-ish)
        sendSlashEffect(pos.x, pos.y + 1.5, pos.z, player.getYRot(), 45, 0);
    }

    @Override
    public float getDamageMultiplier() {
        return PHASE3_DAMAGE;
    }

    @Override
    public AbstractActionTask tryDerive(int actionId) {
        SwordAction action = SwordAction.fromId(actionId);
        if (action == SwordAction.PARRY) {
            return new ParryTask(player, this);
        }
        if (action == SwordAction.TATEGIRI) {
            return new TategiriTask(player);
        }
        return null;
    }

    @Override
    public String getActionBarMessage() {
        if (isInDerivationWindow()) {
            AbstractActionTask derived = tryDerive(SwordAction.TATEGIRI.getId());
            if (derived != null) {
                return String.format("§b[Right-Click] §fTategiri §7(x%.1f)", derived.getDamageMultiplier());
            }
        }
        return super.getActionBarMessage();
    }
}
