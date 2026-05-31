package org.plugin.hardmore.entities.custom.wither.goal.skill;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.projectiles.BeamEntity;
import org.plugin.hardmore.entities.task.*;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.IndicatorUtility;
import org.plugin.hardmore.utility.Progress;

import java.util.List;
import java.util.Objects;
import java.util.EnumSet;

public class AstralRuination<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {

    private final TaskHandler<Option, TaskState> handler;
    private final float damage;
    private final int laserDuration;

    public AstralRuination(Mob self, double probability, int activeTime, int additionCooltime, float damage, int laserDuration, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime);
        this.handler = handler;
        this.damage = damage;
        this.laserDuration = laserDuration;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        this.setFlags(EnumSet.of(Flag.LOOK, Flag.MOVE));

        // Repeat firing multiple times
        for (int i = 0; i < 5; i++) {
            // Warning Phase for each laser
            FrameTask<Option, TaskState> warning = new FrameTask<>(opt -> {
                Mob entity = opt.EntitySupplier().get();
                LivingEntity target = opt.TargetSupplier().get();
                if (Objects.nonNull(entity) && Objects.nonNull(target) && entity.level() instanceof ServerLevel level) {
                    entity.getLookControl().setLookAt(target, 100.0F, 100.0F);
                    Vec3 start = entity.getEyePosition();
                    Vec3 look = entity.getLookAngle();
                    IndicatorUtility.drawLineIndicator(level, start, start.add(look.scale(32)));
                    
                    if (entity.tickCount % 2 == 0) {
                        level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 0.5F, 2.0F);
                    }
                }
                return TaskState.REPEAT;
            }, TaskType.AFTER_STANDING, 0);
            warning.setRepeat(new Progress(0, 5, 1));
            line.addTask(warning);

            // Firing one laser
            line.addTask(new FrameTask<Option, TaskState>(opt -> {
                Mob entity = opt.EntitySupplier().get();
                LivingEntity target = opt.TargetSupplier().get();
                if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
                    if (Objects.nonNull(target)) {
                        entity.getLookControl().setLookAt(target, 100.0F, 100.0F);
                    }
                    
                    level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 2.0F, 2.0F);
                    
                    BeamEntity beam = new BeamEntity(ModEntities.BEAM.get(), level);
                    // アストラル技らしい水色に設定
                    beam.setBeamColor(0.2F, 0.7F, 1.0F);
                    beam.setRadius(0.35F);
                    beam.setGlow(1.5F);
                    beam.setPos(entity.getEyePosition());
                    beam.setLifeTime(laserDuration);
                    level.addFreshEntity(beam);
                    
                    // Instant laser logic (one-shot damage)
                    Vec3 start = entity.getEyePosition();
                    Vec3 look = entity.getLookAngle();
                    Vec3 end = start.add(look.scale(64.0));
                    BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
                    Vec3 actualEnd = blockHit.getLocation();
                    
                    beam.setTargetPos(actualEnd);
                    
                    // Damage entities in the line
                    AABB beamAABB = new AABB(start, actualEnd).inflate(1.0);
                    List<Entity> hitEntities = level.getEntities(entity, beamAABB);
                    for (Entity hit : hitEntities) {
                        if (hit instanceof LivingEntity living && hit.isAlive()) {
                            if (hit.getBoundingBox().inflate(0.5).clip(start, actualEnd).isPresent()) {
                                living.hurt(level.damageSources().mobAttack(entity), damage);
                                living.invulnerableTime = 0;
                            }
                        }
                    }
                    
                    level.sendParticles(ParticleTypes.SONIC_BOOM, actualEnd.x, actualEnd.y, actualEnd.z, 1, 0, 0, 0, 0);
                }
                return TaskState.SUCCESS;
            }, TaskType.AFTER_STANDING, 0));
        }

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (Objects.nonNull(entity)) {
                this.getFlags().remove(Flag.LOOK);
                this.getFlags().remove(Flag.MOVE);
                this.ticking = false;
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 5));

        this.handler.addTaskLine(line);
    }
}
