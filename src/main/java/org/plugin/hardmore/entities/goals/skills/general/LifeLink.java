package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = Hardmore.MODID)
public class LifeLink<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;

    public LifeLink(Mob self,double activationRange , double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        LivingEntity target = self.getTarget();
        if (target == null) {
            this.ticking = false;
            return;
        }

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 0.5F);
                entity.getPersistentData().putUUID("hardmore_lifelink_target", target.getUUID());
                entity.getPersistentData().putInt("hardmore_lifelink_duration", 200 + level);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 10));

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }

    @Override
    public void tick() {
        if (!baseRule()) return;
        if (self.getPersistentData().contains("hardmore_lifelink_duration")) {
            int ticks = self.getPersistentData().getInt("hardmore_lifelink_duration");
            if (ticks > 0) {
                if (self.level() instanceof ServerLevel world) {
                    java.util.UUID targetUUID = self.getPersistentData().getUUID("hardmore_lifelink_target");
                    net.minecraft.world.entity.Entity target = world.getEntity(targetUUID);
                    if (target instanceof LivingEntity) {
                        world.sendParticles(ParticleTypes.HEART, self.getX(), self.getY() + 1.0, self.getZ(), 1, 0.2, 0.2, 0.2, 0.02);
                        world.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.2, 0.2, 0.2, 0.02);
                    }
                }
                self.getPersistentData().putInt("hardmore_lifelink_duration", ticks - 1);
            } else {
                self.getPersistentData().remove("hardmore_lifelink_duration");
                self.getPersistentData().remove("hardmore_lifelink_target");
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (org.plugin.hardmore.utility.DamageRecursionTracker.shouldIgnore(event.getSource())) return;

        LivingEntity entity = event.getEntity();
        if (entity.getPersistentData().contains("hardmore_lifelink_duration")) {
            java.util.UUID targetUUID = entity.getPersistentData().getUUID("hardmore_lifelink_target");
            if (entity.level() instanceof ServerLevel world) {
                net.minecraft.world.entity.Entity target = world.getEntity(targetUUID);
                if (target instanceof LivingEntity livingTarget && livingTarget != entity) {
                    org.plugin.hardmore.utility.DamageRecursionTracker.handle(() -> {
                        float sharedDamage = event.getNewDamage() * 0.5F;
                        livingTarget.hurt(world.damageSources().thorns(entity), sharedDamage);
                    });
                }
            }
        }
    }
}
