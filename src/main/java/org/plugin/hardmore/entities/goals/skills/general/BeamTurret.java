package org.plugin.hardmore.entities.goals.skills.general;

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
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.custom.BeamTurretEntity;

public class BeamTurret<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public BeamTurret(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();

        // 1. Placement at random location around target or current location
        LivingEntity target = self.getTarget();
        Vec3 basePos = (target != null) ? target.position() : self.position();

        // Random offset within 8 blocks
        double ox = (self.getRandom().nextDouble() - 0.5) * 16.0;
        double oz = (self.getRandom().nextDouble() - 0.5) * 16.0;
        double tx = basePos.x + ox;
        double tz = basePos.z + oz;
        double ty = basePos.y;

        // Find ground
        if (self.level() instanceof ServerLevel world) {
            net.minecraft.core.BlockPos bp = new net.minecraft.core.BlockPos((int)tx, (int)ty + 2, (int)tz);
            for (int i = 0; i < 6; i++) {
                if (world.getBlockState(bp.below()).isSolidRender(world, bp.below())) {
                    ty = bp.getY();
                    break;
                }
                bp = bp.below();
            }
        }

        final Vec3 turretPos = new Vec3(tx, ty, tz);
        int type = self.getRandom().nextInt(3);
        int duration = 100 + (level * 2);
        float damage = 4.0F + (level * 0.1F);
        float rotationSpeed = 1.0F + self.getRandom().nextFloat() * 2.0F;

        // 1. Summon Unified Beam Turret Entity
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                BeamTurretEntity turret = new BeamTurretEntity(ModEntities.BEAM_TURRET.get(), world);
                turret.setPos(turretPos.x, turretPos.y, turretPos.z);
                turret.setOwner(entity);
                turret.setLifeTime(duration);
                turret.setBeamType(type);
                turret.setDamage(damage);
                turret.setRotationSpeed(rotationSpeed);
                world.addFreshEntity(turret);
                
                world.playSound(null, turretPos.x, turretPos.y, turretPos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.0F, 1.5F);
                world.sendParticles(ParticleTypes.EXPLOSION, turretPos.x, turretPos.y + 0.5, turretPos.z, 1, 0, 0, 0, 0);
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 20));

        this.handler.addTaskLine(line);
    }
}
