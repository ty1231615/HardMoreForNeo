package org.plugin.hardmore.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;

public class TategiriTask extends AbstractActionTask {
    private static final int ATTACK_TICK = 10;
    private static final int TOTAL_ACTION_TICKS = 12;
    private static final float DAMAGE_MULTIPLIER = 0.8f;

    public TategiriTask(ServerPlayer player) {
        super(player);
    }

    public TategiriTask(ServerPlayer player, boolean isDerivation) {
        super(player);
        // isDerivation was not used in the original implementation, keeping constructor for compatibility
    }

    @Override
    public void start() {
        Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize();
        player.setDeltaMovement(look.x * 0.4, 0.6, look.z * 0.4);
        player.hurtMarked = true;
        syncVelocity();
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.5F);
        
        // Sync animation to clients
        sendAnimation("tategiri");
    }

    @Override
    protected void tickAction() {
        ticks++;
        if (ticks == getAdjustedTicks(ATTACK_TICK)) {
            performSlash();
        } else if (ticks >= getAdjustedTicks(TOTAL_ACTION_TICKS)) {
            completeAction();
        }
    }

    private void performSlash() {
        player.setDeltaMovement(0, -1.2, 0);
        player.hurtMarked = true;
        syncVelocity();
        Vec3 pos = player.position();

        Vec3 attackPos = pos.add(player.getLookAngle().scale(1.5));
        AABB area = new AABB(attackPos.subtract(2, 2, 2), attackPos.add(2, 2, 2));
        
        performAreaAttack(area, DAMAGE_MULTIPLIER, null);

        playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.5F, 0.8F);
        sendSlashEffect(pos.x, pos.y + 1.2, pos.z, player.getYRot(), player.getXRot(), 0);
    }

    @Override
    public String getActionBarMessage() {
        if (isInDerivationWindow()) {
            AbstractActionTask derived = tryDerive(SwordAction.YOKOGIRI.getId());
            if (derived != null) {
                return String.format("§b[Action/Right-Click] §fCrosscut §7(x%.1f)", derived.getDamageMultiplier());
            }
        }
        return super.getActionBarMessage();
    }

    @Override
    public float getDamageMultiplier() {
        return DAMAGE_MULTIPLIER;
    }

    @Override
    public AbstractActionTask tryDerive(int actionId) {
        SwordAction action = SwordAction.fromId(actionId);
        if (action == SwordAction.PARRY) {
            return new ParryTask(player, this);
        }
        if (action == SwordAction.TATEGIRI || action == SwordAction.YOKOGIRI || action == SwordAction.PARRY) {
            return new YokogiriTask(player);
        }
        return null;
    }
}
