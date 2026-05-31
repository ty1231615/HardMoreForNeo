package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

import java.util.List;
import java.util.Objects;

public class AbyssalShackles<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;

    public  AbyssalShackles(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Cast Phase
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.5F);
                level.sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + 1, entity.getZ(), 50, 1.0, 1.0, 1.0, 0.1);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 10));

        // 2. Shackling Phase
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, entity.getBoundingBox().inflate(20.0));
                for (ServerPlayer p : players) {
                    level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.0F, 0.5F);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));

                    // Visual shackles at feet
                    for (int i = 0; i < 20; i++) {
                        level.sendParticles(ParticleTypes.SQUID_INK, p.getX() + (level.random.nextDouble() - 0.5), p.getY(), p.getZ() + (level.random.nextDouble() - 0.5), 1, 0, 0, 0, 0.05);
                    }
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
