package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import org.plugin.hardmore.EntityPatchHandler;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;

import java.util.List;

public class BossifySkill<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;

    public BossifySkill(Mob self, double activeRange, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, activeRange, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.HOSTILE, 2.0F, 1.5F);
                world.sendParticles(ParticleTypes.FLASH, entity.getX(), entity.getY() + 1.0, entity.getZ(), 10, 1.0, 1.0, 1.0, 0.1);

                // 近くのモブをボス化させる
                List<Mob> nearbymobs = world.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(10.0));
                int count = 0;
                for (Mob target : nearbymobs) {
                    if (target == entity) continue;
                    
                    boolean isAlreadyBoss = false;
                    for (String tag : target.getTags()) {
                        if (tag.startsWith("hardmore_boss_level_")) {
                            isAlreadyBoss = true;
                            break;
                        }
                    }

                    if (!isAlreadyBoss) {
                        // 半分のレベルでボス化
                        EntityPatchHandler.setupBoss(target, world, Math.max(1, level / 2));
                        world.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 1.0, target.getZ(), 5, 0.5, 0.5, 0.5, 0.05);
                        count++;
                        if (count >= 3) break; // 一度に最大3体まで
                    }
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 40));

        this.handler.addTaskLine(line);
    }
}
