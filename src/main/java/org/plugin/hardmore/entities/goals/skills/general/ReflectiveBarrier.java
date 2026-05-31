package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Objects;

@EventBusSubscriber(modid = Hardmore.MODID)
public class ReflectiveBarrier<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public ReflectiveBarrier(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public boolean canUse() {
        Entity target = this.self.getTarget();
        if (Objects.nonNull(target)) {
            return this.self.hasLineOfSight(target);
        }
        return false;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        int duration = 100 + level;

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 2.0F);
                entity.getPersistentData().putInt("hardmore_reflective_barrier", duration);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 5));

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }

    @Override
    public void tick() {
        if (!baseRule()) return;
        if (self.getPersistentData().contains("hardmore_reflective_barrier")) {
            int ticks = self.getPersistentData().getInt("hardmore_reflective_barrier");
            if (ticks > 0) {
                if (self.level() instanceof ServerLevel world) {
                    world.sendParticles(ParticleTypes.CRIT, self.getX(), self.getY() + 1.0, self.getZ(), 5, 0.8, 1.2, 0.8, 0.05);
                }
                self.getPersistentData().putInt("hardmore_reflective_barrier", ticks - 1);
            } else {
                self.getPersistentData().remove("hardmore_reflective_barrier");
            }
        }
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getEntity() instanceof Projectile projectile && event.getRayTraceResult().getType() == net.minecraft.world.phys.HitResult.Type.ENTITY) {
            net.minecraft.world.phys.EntityHitResult entityHit = (net.minecraft.world.phys.EntityHitResult) event.getRayTraceResult();
            if (entityHit.getEntity().getPersistentData().contains("hardmore_reflective_barrier")) {
                projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-1.2));
                projectile.setOwner(entityHit.getEntity());
                if (entityHit.getEntity().level() instanceof ServerLevel level) {
                    level.playSound(null, entityHit.getEntity().getX(), entityHit.getEntity().getY(), entityHit.getEntity().getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 2.0F);
                    level.sendParticles(ParticleTypes.FLASH, projectile.getX(), projectile.getY(), projectile.getZ(), 1, 0, 0, 0, 0);
                }
                event.setCanceled(true);
            }
        }
    }
}
