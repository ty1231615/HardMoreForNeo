package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;

public class CallOfTheHorde<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public CallOfTheHorde(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public boolean canUse() {
        return super.canUse() && self.getHealth() < self.getMaxHealth() * 0.4F;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.HOSTILE, 2.0F, 0.5F);
                world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY() + 1.0, entity.getZ(), 100, 2.0, 2.0, 2.0, 0.1);

                int count = 4 + (level / 40);
                for (int i = 0; i < count; i++) {
                    Zombie minion = EntityType.ZOMBIE.create(world);
                    if (minion != null) {
                        double angle = i * (2 * Math.PI / count);
                        minion.setPos(entity.getX() + Math.cos(angle) * 3, entity.getY(), entity.getZ() + Math.sin(angle) * 3);
                        minion.addTag("MOB_SUMMONED");
                        minion.addTag("hardmore_strengthened");
                        minion.addTag("hardmore_boss_level_" + Math.max(1, level / 2));
                        minion.setTarget(entity.getTarget());
                        world.addFreshEntity(minion);
                    }
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 20));

        this.handler.addTaskLine(line);
    }
}
