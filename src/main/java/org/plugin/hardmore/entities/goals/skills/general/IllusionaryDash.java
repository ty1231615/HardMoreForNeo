package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;

import java.util.Objects;

public class IllusionaryDash<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public IllusionaryDash(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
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

        for (int i = 0; i < 3 + (level / 50); i++) {
            line.addTask(new FrameTask<>(opt -> {
                Mob entity = opt.EntitySupplier().get();
                LivingEntity target = entity.getTarget();
                if (entity != null && target != null && entity.level() instanceof ServerLevel world) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.5F);
                    world.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 1.0, entity.getZ(), 10, 0.2, 0.2, 0.2, 0.05);
                    
                    Vec3 dashPos = target.position().add((world.random.nextDouble() - 0.5) * 6, 0, (world.random.nextDouble() - 0.5) * 6);
                    entity.teleportTo(dashPos.x, dashPos.y, dashPos.z);
                    entity.lookAt(target, 360, 360);
                    
                    target.hurt(world.damageSources().mobAttack(entity), 1.0F + (level * 0.2F));
                }
                return TaskState.SUCCESS;
            }, TaskType.AFTER_STANDING, 10));
        }

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
