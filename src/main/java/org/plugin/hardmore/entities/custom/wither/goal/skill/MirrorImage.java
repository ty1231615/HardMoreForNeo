package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;

import org.plugin.hardmore.entities.goals.simpleAction.ForcusTargetBehavior;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;

import java.util.Objects;

public class MirrorImage<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;

    public MirrorImage(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        if (self.level() instanceof ServerLevel level) {
            level.playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 2.0F, 1.0F);
            
            for (int i = 0; i < 2; i++) {
                Mob clone = (Mob) self.getType().create(level);
                if (clone != null) {
                    // Position clone near original
                    double offsetX = level.random.nextDouble() * 6.0 - 3.0;
                    double offsetZ = level.random.nextDouble() * 6.0 - 3.0;
                    clone.setPos(self.getX() + offsetX, self.getY(), self.getZ() + offsetZ);
                    
                    // Copy equipment
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        clone.setItemSlot(slot, self.getItemBySlot(slot).copy());
                    }
                    
                    // Fragile clone: 1 HP
                    Objects.requireNonNull(clone.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(1.0);
                    clone.setHealth(1.0F);
                    
                    // Visual
                    clone.setGlowingTag(true);
                    clone.addTag("hardmore_clone");
                    clone.addTag("MOB_SUMMONED"); // Prevents becoming a boss itself
                    
                    // AI: Focus same target
                    clone.goalSelector.addGoal(1, new ForcusTargetBehavior<>(clone, self.getTarget(), true));
                    
                    level.addFreshEntity(clone);
                    level.sendParticles(ParticleTypes.WITCH, clone.getX(), clone.getY() + 1, clone.getZ(), 20, 0.5, 0.5, 0.5, 0.05);
                }
            }
        }
        this.ticking = false;
    }
}
