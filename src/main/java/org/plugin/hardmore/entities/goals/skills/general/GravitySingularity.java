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
import org.plugin.hardmore.utility.Progress;

import java.util.List;

public class GravitySingularity<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;

    public GravitySingularity(Mob self,double activeRange , double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, activeRange, probability, activeTime, additionCooltime);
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
        Vec3 singularityPos = target.position().add(0, 3, 0);

        // 1. Formation
        FrameTask<Option, TaskState> pullTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawCircleIndicator(world, singularityPos.subtract(0, 3, 0), 8.0);
                world.sendParticles(ParticleTypes.PORTAL, singularityPos.x, singularityPos.y, singularityPos.z, 10, 0.5, 0.5, 0.5, -0.2);
                
                List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(15), e -> e != entity && e.position().distanceToSqr(singularityPos) <= 10 * 10);
                for (LivingEntity e : targets) {
                    Vec3 pull = singularityPos.subtract(e.position()).normalize().scale(0.4);
                    e.setDeltaMovement(e.getDeltaMovement().add(pull));
                    e.hurtMarked = true;
                }
                if (entity.tickCount % 5 == 0) {
                    world.playSound(null, singularityPos.x, singularityPos.y, singularityPos.z, SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        pullTask.setRepeat(new Progress(0, 40, 1));
        line.addTask(pullTask);

        // 2. Collapse
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, singularityPos.x, singularityPos.y, singularityPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.5F);
                world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, singularityPos.x, singularityPos.y, singularityPos.z, 1, 0, 0, 0, 0);
                
                world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(15), e -> e != entity && e.position().distanceToSqr(singularityPos) <= 5 * 5).forEach(e -> {
                    e.hurt(world.damageSources().mobAttack(entity), 5.0F + (level * 1.0F));
                });
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
