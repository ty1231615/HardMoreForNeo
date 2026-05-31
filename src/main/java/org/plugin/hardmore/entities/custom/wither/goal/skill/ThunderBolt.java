package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.Objects;

public class ThunderBolt<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;

    public ThunderBolt(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Locking Phase: Targeted electric particles on target
        FrameTask<Option, TaskState> lockTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity) && Objects.nonNull(target) && entity.level() instanceof ServerLevel level) {
                // ターゲットの足元に円を表示
                IndicatorUtility.drawCircleIndicator(level, target.position(), 2.0);
                
                // 垂直な予兆線
                for (int h = 0; h < 20; h += 2) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + h, target.getZ(), 1, 0.1, 0.1, 0.1, 0.01);
                }

                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 2.5, target.getZ(), 5, 0.2, 0.2, 0.2, 0.05);
                if (entity.tickCount % 5 == 0) {
                    level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BEE_STING, SoundSource.HOSTILE, 1.0F, 1.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        lockTask.setRepeat(new Progress(0, 40, 1));
        line.addTask(lockTask);

        // 2. Strike Phase
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity) && Objects.nonNull(target) && entity.level() instanceof ServerLevel level) {
                LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
                if (lightning != null) {
                    lightning.moveTo(target.position());
                    level.addFreshEntity(lightning);
                }
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 3.0F, 1.0F);
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
