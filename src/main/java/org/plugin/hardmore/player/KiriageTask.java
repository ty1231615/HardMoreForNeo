package org.plugin.hardmore.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KiriageTask extends AbstractActionTask {
    private static final int ATTACK_TICK = 5;
    private static final int TOTAL_ACTION_TICKS = 9;
    private static final float DAMAGE_MULTIPLIER = 0.9f;
    private static final float UPWARD_KNOCKBACK = 0.7f;

    public KiriageTask(ServerPlayer player) {
        super(player);
    }

    @Override
    public void start() {
        // Slight hop
        player.setDeltaMovement(0, 0.2, 0);
        player.hurtMarked = true;
        syncVelocity();
        
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.2F);
        sendAnimation("kiriage");
    }

    @Override
    protected void tickAction() {
        ticks++;
        if (ticks == getAdjustedTicks(ATTACK_TICK)) {
            performKiriage();
        } else if (ticks >= getAdjustedTicks(TOTAL_ACTION_TICKS)) {
            completeAction();
        }
    }

    private void performKiriage() {
        Vec3 pos = player.position();

        Vec3 attackPos = pos.add(player.getLookAngle().scale(1.5));
        AABB area = new AABB(attackPos.subtract(2, 1, 2), attackPos.add(2, 3, 2));
        
        performAreaAttack(area, DAMAGE_MULTIPLIER, target -> {
            // Upward knockback
            if (target instanceof LivingEntity living) {
                living.setDeltaMovement(0, UPWARD_KNOCKBACK, 0);
                living.hurtMarked = true;
            }
        });

        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 1.5F);
        // Slash effect (Vertical, lower position, Type 2)
        sendSlashEffect(pos.x, pos.y + 0.5, pos.z, player.getYRot(), -player.getXRot(), 2);
    }

    @Override
    public float getDamageMultiplier() {
        return DAMAGE_MULTIPLIER;
    }

    @Override
    public AbstractActionTask tryDerive(int actionId) {
        SwordAction action = SwordAction.fromId(actionId);
        if (action == SwordAction.TATEGIRI) { // Right-click -> Tategiri
            return new TategiriTask(player, true);
        }
        return null;
    }
}
