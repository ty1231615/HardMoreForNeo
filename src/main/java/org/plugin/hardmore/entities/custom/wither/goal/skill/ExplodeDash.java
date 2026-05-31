package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.task.*;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.utility.utility;

import java.util.EnumSet;
import java.util.Objects;

public class ExplodeDash<Option extends ActionTaskOption<SkillHandler,Mob, LivingEntity>> extends RangedSkill {

    private final TaskHandler<Option,TaskState> handler;
    public double jumpLength;
    protected Vec3 dashVec = new Vec3(0,0,0);
    protected int dashCount;
    protected float explodeScale;
    protected double dashSpeed = 1.7;
    protected double Ypos = 0;
    protected Vec3 startPos = null;

    public ExplodeDash(Mob entity, double activeRange, double probability, int activeTime, int additionCooltime, double jumpLength, int dashCount, float explodeScale, TaskHandler<Option, TaskState> taskHandler) {
        super(entity, activeRange, probability, activeTime, additionCooltime);
        this.handler = taskHandler;
        this.jumpLength = jumpLength;
        this.dashCount = dashCount;
        this.explodeScale = explodeScale;
    }

    private Integer baseDashCount = null;
    private Float baseExplodeScale = null;

    @Override
    protected void onLevelSet() {
        if (baseDashCount == null) baseDashCount = this.dashCount;
        if (baseExplodeScale == null) baseExplodeScale = this.explodeScale;

        this.explodeScale = baseExplodeScale + (this.level * 0.01F);
        this.dashCount = baseDashCount + (this.level / 50); // 増加頻度を大幅に減らす
    }

    @Override
    public void start() {
        this.ticking = true;
        this.runTask();
    }

    @Override
    public boolean needsMoveFlag() {
        return true;
    }

    public void runTask() {
        TaskLine<Option, TaskState> line = new TaskLine<>();
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity)) {
                this.startPos = entity.position(); // 発動時の場所を記憶
                if (entity.level() instanceof ServerLevel level) {
                    level.playSound(null,entity.getX(),entity.getEyeY(),entity.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE,2F,0.9F);
                    level.sendParticles(ParticleTypes.SOUL,entity.getX(),entity.getEyeY(),entity.getZ(),300,0,0,0,1);
                }
            }
            return TaskState.SUCCESS;

        },TaskType.AFTER_STANDING,0));
        FrameTask<Option,TaskState> focusTarget = FrameTaskUtil.MovingToTarget(TaskType.AFTER_STANDING,0);
        focusTarget.setRepeat(new Progress(0,10,1));
        line.addTask(focusTarget);
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity) && Objects.nonNull(target)) {
                entity.setDeltaMovement(Vec3.directionFromRotation(0, utility.random.nextFloat() * 360).multiply(jumpLength,1,jumpLength));
                this.Ypos = target.getY();
            }
            return TaskState.SUCCESS;

        },TaskType.AFTER_STANDING,0));
        FrameTask<Option,TaskState> AngleSet = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity)) {
                entity.addDeltaMovement(new Vec3(0,this.Ypos - entity.getY(),0));
            }
            return TaskState.REPEAT;
        },TaskType.CONTINUE, 0);
        AngleSet.setRepeat(new Progress(0,dashCount+10,1));
        line.addTask(AngleSet);
        
        // --- Indicator Phase ---
        FrameTask<Option, TaskState> indicatorTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity) && Objects.nonNull(target)) {
                this.dashVec = target.getEyePosition().subtract(entity.getEyePosition()).normalize();
                if (entity.level() instanceof ServerLevel level) {
                    Vec3 start = entity.getEyePosition();
                    double dashDistance = dashSpeed * dashCount;
                    IndicatorUtility.drawLineIndicator(level, start, start.add(this.dashVec.scale(dashDistance)));
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        indicatorTask.setRepeat(new Progress(0, 10, 1));
        line.addTask(indicatorTask);

        FrameTask<Option,TaskState> ExDash = new FrameTask<>(opt -> {

            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();

            if (Objects.nonNull(entity) && Objects.nonNull(target)) {
                if (entity.level() instanceof ServerLevel level) {
                    entity.addDeltaMovement(this.dashVec.multiply(dashSpeed,dashSpeed,dashSpeed));
                    entity.getLookControl().setLookAt(this.dashVec);
                    level.playSound(null,entity.getX(),entity.getEyeY(),entity.getZ(),SoundEvents.WITHER_BREAK_BLOCK,SoundSource.HOSTILE,1.5F,1.2F);
                    level.sendParticles(ParticleTypes.ASH,entity.getX(),entity.getY(),entity.getZ(),50,0,0,0,1);
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,entity.getX(),entity.getY(),entity.getZ(),200,0,0,0,1);
                    level.sendParticles(ParticleTypes.CLOUD,entity.getX(),entity.getY(),entity.getZ(),300,0,0,0,0.3);
                    level.explode(entity,entity.getX(),entity.getEyeY(),entity.getZ(),this.explodeScale, Level.ExplosionInteraction.MOB);
                    target.invulnerableTime = 0;
                }
            }

            return TaskState.REPEAT;
        },TaskType.AFTER_STANDING,0);
        ExDash.setRepeat(new Progress(0,dashCount,1));
        line.addTask(ExDash);
        line.addTask(FrameTask.extension(TaskType.AFTER_STANDING,5));
        line.addTask(new FrameTask<>(opt -> {

            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity)) {
                if (this.startPos != null) {
                    entity.teleportTo(this.startPos.x, this.startPos.y, this.startPos.z); // 発動時の場所に戻る
                } else {
                    entity.addDeltaMovement(new Vec3(0,1,0));
                }
                this.getFlags().remove(Flag.LOOK);
                this.getFlags().remove(Flag.MOVE);
                this.ticking = false;
            }
            return TaskState.SUCCESS;

        },TaskType.AFTER_STANDING,0));
        handler.addTaskLine(line);
    }
}
