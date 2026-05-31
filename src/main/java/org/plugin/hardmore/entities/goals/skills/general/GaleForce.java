package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;

import java.util.List;

public class GaleForce<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double range;

    public GaleForce(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double range, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.range = range;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Warning
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                Vec3 start = entity.position();
                Vec3 end = start.add(entity.getLookAngle().scale(range));
                IndicatorUtility.drawLineIndicator(world, start, end);
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.0F, 0.5F);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 15));

        // 2. Blast
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PHANTOM_BITE, SoundSource.HOSTILE, 2.0F, 0.2F);
                
                Vec3 look = entity.getLookAngle();
                for (int i = 0; i < range; i++) {
                    Vec3 p = entity.position().add(look.scale(i));
                    world.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 1.0, p.z, 5, 0.5, 0.5, 0.5, 0.1);
                }

                List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(range), e -> {
                    if (e == entity) return false;
                    Vec3 toTarget = e.position().subtract(entity.position());
                    double dot = toTarget.normalize().dot(look);
                    return dot > 0.9 && toTarget.lengthSqr() <= range * range;
                });

                for (LivingEntity target : targets) {
                    target.hurt(world.damageSources().mobAttack(entity), 3.0F + (level * 0.5F));
                    target.setDeltaMovement(look.scale(3.0).add(0, 0.5, 0));
                    target.hurtMarked = true;
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
