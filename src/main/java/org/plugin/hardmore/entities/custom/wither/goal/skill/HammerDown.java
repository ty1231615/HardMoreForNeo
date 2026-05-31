package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.task.*;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.Objects;

public class HammerDown<Option extends ActionTaskOption<SkillHandler,Mob,LivingEntity>> extends AbstractSkill {

    public TaskHandler<Option, TaskState> handler;

    public HammerDown(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {

        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        line.addTask(FrameTaskUtil.MovingToTarget(TaskType.AFTER_STANDING,0));
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity)) {
                if (entity.level() instanceof ServerLevel level) {
                    target.addDeltaMovement(new Vec3(0,-10,0));
                    level.playSound(null,entity.getX(),entity.getEyeY(),entity.getZ(),SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2F,0.8F);
                }
            }

            return TaskState.SUCCESS;
        },TaskType.CONTINUE, 0));
        // 20-tick delay with telegraphing
        FrameTask<Option, TaskState> telegraphTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                double radius = 20.0;
                IndicatorUtility.drawCircleIndicator(level, entity.position(), radius);
                if (entity.tickCount % 5 == 0) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
                level.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY() + 0.1, entity.getZ(), 5, 0.5, 0.1, 0.5, 0.02);
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        telegraphTask.setRepeat(new Progress(0, 20, 1));
        line.addTask(telegraphTask);

        FrameTask<Option,TaskState> UpperFly = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity)) {
                entity.addDeltaMovement(new Vec3(0,1,0));
            }
            return TaskState.REPEAT;
        },TaskType.AFTER_STANDING, 0);
        UpperFly.setRepeat(new Progress(0,10,1));
        line.addTask(UpperFly);
        FrameTask<Option,TaskState> OnGroundExplode = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity)) {
                entity.addDeltaMovement(new Vec3(0, -5, 0));
                if (entity.level() instanceof ServerLevel level && !level.isEmptyBlock(entity.blockPosition().below())) {
                    for (int i = 0; i < 5; i++) {
                        LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT,level);
                        bolt.setPos(entity.getPosition(0));
                        level.addFreshEntity(bolt);
                    }
                    level.sendParticles(ParticleTypes.SOUL, entity.getX(),entity.getEyeY(),entity.getZ(), 250, 0 ,0, 0, 3);
                    level.sendParticles(ParticleTypes.ASH, entity.getX(),entity.getEyeY(),entity.getZ(), 100, 0 ,0, 0, 1);
                    level.sendParticles(ParticleTypes.WHITE_SMOKE, entity.getX(),entity.getEyeY(),entity.getZ(), 500, 0 ,0, 0, 0.3);
                    level.playSound(null, entity.getX(),entity.getY(),entity.getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 2F, 1.2F);
                    level.explode(entity,entity.getX(),entity.getY(),entity.getZ(),20F, Level.ExplosionInteraction.MOB);
                    return TaskState.SUCCESS;
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        OnGroundExplode.setRepeat(new Progress(0,20, 1));
        line.addTask(OnGroundExplode);
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        },TaskType.AFTER_STANDING, 0));
        this.handler.addTaskLine(line);

    }
}
