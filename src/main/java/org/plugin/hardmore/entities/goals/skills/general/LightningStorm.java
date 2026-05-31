package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.List;

public class LightningStorm<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double radius;

    public LightningStorm(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double radius, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.radius = radius;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        FrameTask<Option, TaskState> stormTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                if (entity.tickCount % 5 == 0) {
                    double angle = world.random.nextDouble() * 2 * Math.PI;
                    double r = world.random.nextDouble() * radius;
                    Vec3 strikePos = entity.position().add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
                    
                    IndicatorUtility.drawCircleIndicator(world, strikePos, 2.0);
                    
                    // Delay strike by 10 ticks (approx 0.5s) - for simplicity in this task we use a separate task or just immediate with warning
                    // To keep it simple but fair:
                    if (world.random.nextDouble() < 0.3) {
                        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world);
                        if (bolt != null) {
                            bolt.setPos(strikePos.x, strikePos.y, strikePos.z);
                            bolt.setVisualOnly(true);
                            world.addFreshEntity(bolt);
                            
                            world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius + 5), e -> e != entity && e.position().distanceToSqr(strikePos) <= 2.0 * 2.0).forEach(e -> {
                                e.hurt(world.damageSources().mobAttack(entity), 4.0F + (level * 0.6F));
                            });
                        }
                    }
                }
                world.sendParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), entity.getY() + 3.0, entity.getZ(), 10, radius, 1.0, radius, 0.1);
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        stormTask.setRepeat(new Progress(0, 100, 1));
        line.addTask(stormTask);

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
