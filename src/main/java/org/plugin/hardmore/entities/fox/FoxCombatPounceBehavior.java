package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.phys.Vec3;










/**
 * Goal for tamed foxes to pounce on combat targets
 */
public class FoxCombatPounceBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private int timer;

    public FoxCombatPounceBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        if (this.entity.isSleeping() || this.entity.isSitting()) return false;
        
        // Do not pounce if holding a gun
        if (this.entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).getItem() instanceof org.plugin.hardmore.items.GunItem) return false;

        LivingEntity target = this.entity.getTarget();
        if (target == null || !target.isAlive()) return false;

        // Distance check (approx 4-12 blocks)
        double distSqr = this.entity.distanceToSqr(target);
        if (distSqr < 16.0 || distSqr > 144.0) return false;

        // Cooldown check
        if (this.entity.getPersistentData().getInt("hardmore:combat_pounce_cd") > 0) return false;

        return this.entity.onGround() && this.entity.getRandom().nextInt(10) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.entity.onGround() || this.timer < 20;
    }

    @Override
    public void start() {
        this.timer = 0;
        LivingEntity target = this.entity.getTarget();
        if (target != null) {
            this.entity.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }

    @Override
    public void tick() {
        this.timer++;
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;

        this.entity.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // Jump after a short delay (approx 8 ticks)
        if (this.timer == 8) {
            this.entity.setIsPouncing(true);
            
            Vec3 dir = target.position().subtract(this.entity.position());
            Vec3 jumpVec = new Vec3(dir.x, 0, dir.z).normalize().scale(0.8D).add(0, 0.4D, 0);
            this.entity.setDeltaMovement(jumpVec);
            
            // Set cooldown (approx 3 seconds)
            this.entity.getPersistentData().putInt("hardmore:combat_pounce_cd", 60);
        }

        // Simple check if target is hit while in air
        if (this.timer > 10 && this.entity.getBoundingBox().inflate(0.2).intersects(target.getBoundingBox())) {
            this.entity.doHurtTarget(target);
            this.timer = 20; // Transition to landing
        }
    }

    @Override
    public void stop() {
        this.entity.setIsPouncing(false);
    }
}