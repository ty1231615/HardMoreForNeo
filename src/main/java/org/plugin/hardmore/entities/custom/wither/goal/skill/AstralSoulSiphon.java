package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.*;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.Progress;

import java.util.Objects;

public class AstralSoulSiphon<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;
    private final float damagePerTick;
    private final float healMultiplier;

    public AstralSoulSiphon(Mob self, double probability, int activeTime, int additionCooltime, float damagePerTick, float healMultiplier, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.damagePerTick = damagePerTick;
        this.healMultiplier = healMultiplier;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Initial Blast / Connection
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.5F);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        // 2. Channeled Siphoning
        FrameTask<Option, TaskState> siphonTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = opt.TargetSupplier().get();
            if (Objects.nonNull(entity) && Objects.nonNull(target) && entity.level() instanceof ServerLevel level) {
                if (entity.distanceTo(target) < 24.0) {
                    // Drain HP
                    target.hurt(level.damageSources().mobAttack(entity), damagePerTick);
                    target.invulnerableTime = 0;
                    
                    // Heal Boss
                    entity.heal(damagePerTick * healMultiplier);

                    // Visual: Particle stream from target to boss
                    Vec3 start = target.position().add(0, 1, 0);
                    Vec3 end = entity.getEyePosition();
                    Vec3 dir = end.subtract(start).normalize();
                    double dist = start.distanceTo(end);
                    
                    for (int i = 0; i < 5; i++) {
                        double d = level.random.nextDouble() * dist;
                        Vec3 pPos = start.add(dir.scale(d));
                        level.sendParticles(ParticleTypes.SOUL, pPos.x, pPos.y, pPos.z, 1, 0.1, 0.1, 0.1, 0.02);
                        level.sendParticles(ParticleTypes.SCULK_SOUL, pPos.x, pPos.y, pPos.z, 1, 0, 0, 0, 0);
                    }

                    if (entity.tickCount % 10 == 0) {
                        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0F, 1.5F);
                    }
                } else {
                    return TaskState.SUCCESS; // Break if too far
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        siphonTask.setRepeat(new Progress(0, 60, 1)); // 3 seconds siphon
        line.addTask(siphonTask);

        // 3. End
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
