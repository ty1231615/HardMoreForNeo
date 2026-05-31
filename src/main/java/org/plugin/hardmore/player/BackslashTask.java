package org.plugin.hardmore.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.network.packet.ForceLookPacket;

public class BackslashTask extends AbstractActionTask {
    private Entity target;
    private static final int DASH_TICKS = 6;
    private static final int ATTACK_TICK = 7;
    private static final int TOTAL_ACTION_TICKS = 12;
    private static final float DAMAGE_MULTIPLIER = 0.9f;
    private Vec3 dashVector;

    public BackslashTask(ServerPlayer player) {
        super(player);
    }

    @Override
    public boolean canStart() {
        int targetId = player.getPersistentData().getInt(LAST_SLASH_TARGET_KEY);
        this.target = player.level().getEntity(targetId);
        return target instanceof LivingEntity && target.isAlive() && target.distanceTo(player) < 15;
    }

    @Override
    public void start() {
        if (target == null) return;

        // Calculate position behind target
        Vec3 targetPos = target.position();
        Vec3 targetLook = target.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 behindPos = targetPos.subtract(targetLook.scale(1.5));
        
        // Calculate dash vector
        dashVector = behindPos.subtract(player.position());
        double dist = dashVector.length();
        
        if (dist > 0.1) {
            // Scale dash to complete in DASH_TICKS
            dashVector = dashVector.scale(1.0 / DASH_TICKS);
            player.setDeltaMovement(dashVector.x, dashVector.y + 0.1, dashVector.z);
            player.hurtMarked = true;
            syncVelocity();
            
            // Set invulnerability during dash
            player.getPersistentData().putBoolean("hardmore_backslash_invulnerable", true);
        }

        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.8F);
    }

    @Override
    protected void tickAction() {
        ticks++;
        
        // Maintain dash velocity during dash ticks
        if (ticks <= DASH_TICKS && dashVector != null) {
            player.setDeltaMovement(dashVector.x, dashVector.y, dashVector.z);
            player.hurtMarked = true;
            
            // Look at target during dash
            lookAtTarget();
        }

        if (ticks == ATTACK_TICK) {
            // End invulnerability
            player.getPersistentData().remove("hardmore_backslash_invulnerable");
            performBackslash();
        } else if (ticks >= TOTAL_ACTION_TICKS) {
            completeAction();
        }
    }

    @Override
    protected void completeAction() {
        super.completeAction();
        player.getPersistentData().remove("hardmore_backslash_invulnerable");
    }

    private void lookAtTarget() {
        if (target == null) return;
        Vec3 toTarget = target.position().add(0, target.getEyeHeight() * 0.5, 0).subtract(player.getEyePosition());
        double yaw = -Math.toDegrees(Math.atan2(toTarget.x, toTarget.z));
        double pitch = -Math.toDegrees(Math.atan2(toTarget.y, Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z)));
        
        player.setYRot((float) yaw);
        player.setXRot((float) pitch);
        PacketDistributor.sendToPlayer(player, new ForceLookPacket((float) yaw, (float) pitch));
    }

    private void performBackslash() {
        Vec3 pos = player.position();

        // Stop movement for attack
        player.setDeltaMovement(0, 0, 0);
        player.hurtMarked = true;
        syncVelocity();

        // Area of effect
        AABB area = player.getBoundingBox().inflate(3.5, 1.5, 3.5);
        
        performAreaAttack(area, DAMAGE_MULTIPLIER, null);

        playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.5F, 1.2F);
        
        // Sync visuals
        sendSlashEffect(pos.x, pos.y + 1.2, pos.z, player.getYRot(), 0, 1);
        sendAnimation("yokogiri");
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
        if (action == SwordAction.TATEGIRI) { // Chain back to Tategiri
            return new TategiriTask(player);
        }
        return null;
    }
}
