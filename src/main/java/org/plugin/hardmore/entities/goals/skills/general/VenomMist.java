package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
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

public class VenomMist<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public VenomMist(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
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
        int duration = 200 + (level); // 基礎時間を倍増、倍率を抑制 (旧: 100 + level*2)
        float radius = 5.0F + (level * 0.02F); // 基礎範囲を拡大、倍率を抑制 (旧: 3.0F + level*0.05F)

        // 1. Warning Phase
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                IndicatorUtility.drawCircleIndicator(world, entity.position(), radius);
                if (entity.tickCount % 5 == 0) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.HOSTILE, 1.0F, 1.5F);
                }
                world.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, entity.getX(), entity.getY() + 0.5, entity.getZ(), 5, radius / 2, 0.2, radius / 2, 0.02);
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 15, 1));
        line.addTask(warningTask);

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.HOSTILE, 1.0F, 0.5F);
                AreaEffectCloud cloud = new AreaEffectCloud(world, entity.getX(), entity.getY(), entity.getZ());
                cloud.setRadius(radius);
                cloud.setDuration(duration);
                // 毒の強さを底上げ
                cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 2 + (this.level / 100)));
                cloud.setParticle(ParticleTypes.SPORE_BLOSSOM_AIR);
                world.addFreshEntity(cloud);
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
