package org.plugin.hardmore.entities.fox;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Fox;
import org.plugin.hardmore.mixins.FoxAccessor;

















/**
 * Behavior for tamed foxes to call reinforcements when attacking a target (SBL Refactored)
 */
public class FoxReinforcementBehavior<E extends Fox> extends Goal {
    protected final E entity;
    private LivingEntity target;

    public FoxReinforcementBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
}

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        if (!this.entity.getPersistentData().getBoolean("hardmore:is_tamed")) return false;
        if (this.entity.getPersistentData().getBoolean("hardmore:is_ordered_to_sit")) return false;
        
        LivingEntity target = this.entity.getTarget();
        if (target == null || !target.isAlive()) return false;
        
        if (this.entity.getPersistentData().getInt("hardmore:reinforcement_cooldown") > 0) return false;
        
        if (this.entity.distanceToSqr(target) > 144.0) return false;

        this.target = target;
        return true;
    }

    @Override
    public void start() {
        ServerLevel level = (ServerLevel) this.entity.level();
        this.entity.playSound(SoundEvents.FOX_SCREECH, 1.0F, 1.2F);
        this.entity.getPersistentData().putInt("hardmore:reinforcement_cooldown", 600);
        
        level.sendParticles(ParticleTypes.ANGRY_VILLAGER, this.entity.getX(), this.entity.getY() + 1.0, this.entity.getZ(), 5, 0.5, 0.5, 0.5, 0.0);
        
        int count = 2 + this.entity.getRandom().nextInt(3);
        for (int i = 0; i < count; i++) {
            Fox reinforcement = EntityType.FOX.create(level);
            if (reinforcement != null) {
                double angle = i * (2 * Math.PI / count) + (this.entity.getRandom().nextDouble() * 0.5);
                double dist = 4.0 + this.entity.getRandom().nextDouble() * 2.0;
                double x = target.getX() + Math.cos(angle) * dist;
                double z = target.getZ() + Math.sin(angle) * dist;
                double y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int)x, (int)z);
                
                reinforcement.moveTo(x, y, z, this.entity.getRandom().nextFloat() * 360.0F, 0.0F);
                reinforcement.setTarget(target);
                
                reinforcement.getPersistentData().putBoolean("hardmore:is_reinforcement", true);
                reinforcement.getPersistentData().putInt("hardmore:reinforcement_timer", 300);
                
                reinforcement.setVariant(this.entity.getVariant());
                
                if (this.entity.getPersistentData().hasUUID("hardmore:owner_uuid")) {
                    ((FoxAccessor) reinforcement).invokeAddTrustedUUID(this.entity.getPersistentData().getUUID("hardmore:owner_uuid"));
                }

                reinforcement.setCanPickUpLoot(false);

                level.addFreshEntity(reinforcement);
                
                level.sendParticles(ParticleTypes.POOF, x, y + 0.5, z, 5, 0.2, 0.2, 0.2, 0.0);
                reinforcement.playSound(SoundEvents.FOX_SNIFF, 1.0F, 1.0F);
            }
        }
    }
}