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

import java.util.ArrayList;
import java.util.List;

public class ChainLightning<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final double chainRange;

    public ChainLightning(Mob self, double probability, int activeTime, int additionCooltime, double activationRange, double chainRange, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.chainRange = chainRange;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity target = entity.getTarget();
            if (entity != null && target != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.0F, 1.5F);
                
                List<LivingEntity> hitEntities = new ArrayList<>();
                LivingEntity current = target;
                int maxChains = 3 + (level / 30);

                for (int i = 0; i < maxChains; i++) {
                    if (current == null) break;
                    hitEntities.add(current);
                    
                    // Visual
                    LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(world);
                    if (lightning != null) {
                        lightning.setPos(current.getX(), current.getY(), current.getZ());
                        lightning.setVisualOnly(true);
                        world.addFreshEntity(lightning);
                    }
                    current.hurt(world.damageSources().mobAttack(entity), 2.0F + (level * 0.4F));
                    world.sendParticles(ParticleTypes.ELECTRIC_SPARK, current.getX(), current.getY() + 1.0, current.getZ(), 20, 0.5, 0.5, 0.5, 0.1);

                    // Find next target
                    final LivingEntity finalCurrent = current;
                    current = world.getEntitiesOfClass(LivingEntity.class, current.getBoundingBox().inflate(chainRange), 
                        e -> e != entity && !hitEntities.contains(e) && e.position().distanceToSqr(finalCurrent.position()) <= chainRange * chainRange)
                        .stream().findFirst().orElse(null);
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 5));

        this.handler.addTaskLine(line);
    }
}
