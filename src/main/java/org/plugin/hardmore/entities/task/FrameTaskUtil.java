package org.plugin.hardmore.entities.task;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;

import java.util.Objects;

public class FrameTaskUtil {

    public static <O extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> FrameTask<O,TaskState> MovingToTarget(TaskType type, int delay) {
        return new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();

            if (Objects.nonNull(entity) && Objects.nonNull(target)) {
                Vec3 toVelocity = target.getEyePosition().subtract(entity.getEyePosition());
                entity.setDeltaMovement(toVelocity.x / 2, 0, toVelocity.z / 2);
            }

            return TaskState.REPEAT;
        },type,delay);
    }

}
