package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.utility;

import java.util.Objects;

public class RandomMove<Option extends ActionTaskOption<SkillHandler,Mob, LivingEntity>> extends AbstractSkill {
    public double speed;
    public SoundEvent dashSound;
    public int maxDash;
    public int interval;
    public TaskHandler<Option,TaskState> handler;
    public RandomMove(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option,TaskState> handler, double speed, int maxDash, SoundEvent moveSound, int dashInterval) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.speed = speed;
        this.maxDash = maxDash;
        this.dashSound = moveSound;
        this.interval = dashInterval;
    }

    @Override
    public boolean needsMoveFlag() {
        return true;
    }

    public FrameTask<Option, TaskState> getDashTask(TaskType type, int delay) {
        return new FrameTask<>(option -> {
            Mob entity = option.EntitySupplier().get();
            if (Objects.nonNull(entity)) {
                if (entity.level() instanceof ServerLevel level) {
                    level.playSound(null,self.getX(),self.getY(),self.getZ(), this.dashSound, SoundSource.HOSTILE, 1.3F, 1.3F);
                }
                entity.addDeltaMovement(Vec3.directionFromRotation(0, utility.random.nextFloat() * 360).multiply(speed,speed,speed));
            }
            return TaskState.SUCCESS;
        }, type,delay);
    }

    @Override
    public void start() {

        TaskLine<Option,TaskState> line = new TaskLine<>();

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = true;
            return TaskState.SUCCESS;
        },TaskType.CONTINUE,0));
        for (int i = 0; i < utility.random.nextInt(maxDash); i++) {
            line.addTask(this.getDashTask(TaskType.AFTER_STANDING,this.interval));
        }
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        },TaskType.CONTINUE,3));

        handler.addTaskLine(line);
    }
}
