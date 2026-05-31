package org.plugin.hardmore.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

public class YokogiriChainTask extends AbstractActionTask {
    private final int chainCount;
    private final int attackTick;
    private final int totalTicks;
    private static final float DAMAGE_MULTIPLIER = 0.6f;
    private static final float KNOCKBACK_STRENGTH = 0.4f;

    public YokogiriChainTask(ServerPlayer player, int chainCount) {
        super(player);
        this.chainCount = chainCount;
        
        if (chainCount == 1) {
            this.attackTick = 3;
            this.totalTicks = 15;
        } else {
            this.attackTick = 2;
            this.totalTicks = 8;
        }
    }

    @Override
    public void start() {
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 1.3F + (chainCount * 0.2F));
        sendAnimation("animation.attack.sword.yokogiri." + chainCount);
    }

    @Override
    public boolean isChainAttack() {
        return true;
    }

    @Override
    protected void tickAction() {
        ticks++;
        if (ticks == getAdjustedTicks(attackTick)) {
            performChainAttack();
        } else if (ticks >= getAdjustedTicks(totalTicks)) {
            completeAction();
        }
    }

    @Override
    protected void completeAction() {
        super.completeAction();
        sendAnimation("stop");
    }

    private void performChainAttack() {
        Vec3 pos = player.position();
        Vec3 look = player.getLookAngle();
        
        // Small dash for chain
        Vec3 dash = look.multiply(1, 0, 1).normalize().scale(chainCount == 1 ? 0.7 : 0.4);
        player.setDeltaMovement(dash.x, 0, dash.z);
        player.hurtMarked = true;
        syncVelocity();

        AABB area = player.getBoundingBox().inflate(3.0, 1.5, 3.0);
        
        performAreaAttack(area, DAMAGE_MULTIPLIER, target -> {
            if (target instanceof LivingEntity living) {
                Vec3 kb = living.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(KNOCKBACK_STRENGTH);
                living.setDeltaMovement(kb.x, 0.3, kb.z);
                living.hurtMarked = true;
            }
        });

        // Save the closest target for follow-up skills like Backslash
        player.level().getEntities(player, area, e -> e instanceof LivingEntity).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .ifPresent(target -> player.getPersistentData().putInt(LAST_SLASH_TARGET_KEY, target.getId()));

        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 1.2F + (chainCount * 0.1F));
        
        Vec3 effectPos = pos.add(look.multiply(1, 0, 1).normalize().scale(0.5));
        float yOffset = (chainCount == 1) ? 1.2f : 1.1f;

        sendSlashEffect(effectPos.x, pos.y + yOffset, effectPos.z, player.getYRot(), 0, 1);
    }

    @Override
    public float getDamageMultiplier() {
        return DAMAGE_MULTIPLIER;
    }

    @Override
    public AbstractActionTask tryChainAttack(int actionId) {
        if (ticks < 2) return null; 
        SwordAction action = SwordAction.fromId(actionId);
        if (chainCount < 2 && (action == SwordAction.YOKOGIRI || action == SwordAction.TATEGIRI || action == SwordAction.PARRY)) {
            YokogiriChainTask next = new YokogiriChainTask(player, chainCount + 1);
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
        if (action == SwordAction.TATEGIRI) { // Right-click derivation
            BackslashTask next = new BackslashTask(player);
            if (next.canStart()) {
                return next;
            }
            return new TategiriTask(player);
        } else if (action == SwordAction.YOKOGIRI) { // Rush derivation
            return new RushTask(player);
        }
        return null;
    }

    @Override
    public String getActionBarMessage() {
        if (active) {
            if (chainCount < 2) {
                AbstractActionTask chain = tryChainAttack(SwordAction.PARRY.getId());
                if (chain != null) {
                    return String.format("§e[Action] §fNext Chain Attack §7(x%.1f)", chain.getDamageMultiplier());
                }
            }
        } else if (isInDerivationWindow()) {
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
