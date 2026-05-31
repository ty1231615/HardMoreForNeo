package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

import java.util.Objects;

public class GuardianShield<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public GuardianShield(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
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

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 1.5F, 0.8F);
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 0.5F);
                
                int duration = 100 + (level * 2);
                int amplifier = level / 50;
                entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, amplifier));
                entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, duration, 0));
                
                world.sendParticles(ParticleTypes.INSTANT_EFFECT, entity.getX(), entity.getY() + 1.0, entity.getZ(), 50, 1.0, 1.0, 1.0, 0.1);
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 5));

        this.handler.addTaskLine(line);
    }
}
