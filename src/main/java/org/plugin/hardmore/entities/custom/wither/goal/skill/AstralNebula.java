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
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.Progress;

import java.util.List;
import java.util.Objects;

public class AstralNebula<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;

    public AstralNebula(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Formation (Grace Period added)
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.5F, 1.2F); // Pitch increased for warning
                level.sendParticles(ParticleTypes.FLASH, entity.getX(), entity.getY() + 1.5, entity.getZ(), 20, 1.0, 1.0, 1.0, 0.1);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 30)); // 1.5s grace time before nebula starts

        // 2. Persistent Area Effect (Nerfed)
        FrameTask<Option, TaskState> areaTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                Vec3 center = entity.position().add(0, 1.5, 0);
                double radius = 10.0; // Reduced from 15.0 to 10.0

                // Visual: Large Sphere of particles (density adjusted)
                for (int i = 0; i < 20; i++) {
                    double theta = level.random.nextDouble() * 2 * Math.PI;
                    double phi = level.random.nextDouble() * Math.PI;
                    double r = radius * (0.8 + level.random.nextDouble() * 0.2);
                    
                    double x = center.x + r * Math.sin(phi) * Math.cos(theta);
                    double y = center.y + r * Math.cos(phi);
                    double z = center.z + r * Math.sin(phi) * Math.sin(theta);
                    
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y, z, 1, 0, 0, 0, 0.05);
                    if (level.random.nextBoolean()) {
                        level.sendParticles(ParticleTypes.DRAGON_BREATH, x, y, z, 1, 0, 0, 0, 0.02);
                    }
                }

                // Effect on Players in range (Nerfed effects)
                List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, entity.getBoundingBox().inflate(radius));
                for (ServerPlayer p : players) {
                    if (p.distanceTo(entity) <= radius) {
                        // Blindness removed as it's too disorienting with other effects
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0)); // Reduced from level 1 to 0
                        p.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0)); // Reduced from level 2 to 0
                        
                        if (level.random.nextInt(20) == 0) {
                            level.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getEyeY(), p.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
                        }
                    }
                }

                // Buff to Boss while inside nebula (Nerfed)
                entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, true, false)); // Reduced from level 2 to 0
                // entity.heal(0.5F); // Healing removed

                if (entity.tickCount % 20 == 0) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 0.7F, 0.5F);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.CONTINUE, 0);
        areaTask.setRepeat(new Progress(0, 120, 1)); // Duration reduced from 10s to 6s
        line.addTask(areaTask);

        // 3. Dissipation
        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
