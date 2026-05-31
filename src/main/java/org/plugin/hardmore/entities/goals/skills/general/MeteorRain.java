package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.LargeFireball;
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

import java.util.ArrayList;
import java.util.List;

public class MeteorRain<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends RangedSkill {
    private final TaskHandler<Option, TaskState> handler;
    private final List<Vec3> spawnPositions = new ArrayList<>();

    public MeteorRain(Mob self,double activationRange, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, activationRange, probability, activeTime, additionCooltime);
        this.handler = handler;
    }

    @Override
    public void start() {
        this.ticking = true;
        TaskLine<Option, TaskState> line = new TaskLine<>();
        int count = 5 + (level / 50); // 基礎値を増加、倍率を抑制 (旧: 3 + level/30)
        spawnPositions.clear();

        // 1. Target Selection & Warning Phase
        FrameTask<Option, TaskState> warningTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                if (spawnPositions.isEmpty()) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.0F, 0.5F);
                    List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(30.0), e -> e != entity);
                    if (!targets.isEmpty()) {
                        for (int i = 0; i < count; i++) {
                            LivingEntity target = targets.get(world.random.nextInt(targets.size()));
                            double x = target.getX() + (world.random.nextDouble() - 0.5) * 10;
                            double z = target.getZ() + (world.random.nextDouble() - 0.5) * 10;
                            spawnPositions.add(new Vec3(x, target.getY(), z));
                        }
                    } else {
                        return TaskState.SUCCESS; // ターゲットがいなければ終了
                    }
                }

                // インジケーター表示
                for (Vec3 pos : spawnPositions) {
                    IndicatorUtility.drawCircleIndicator(world, pos, 3.0);
                }
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);
        warningTask.setRepeat(new Progress(0, 20, 1));
        line.addTask(warningTask);

        // 2. Fire Phase
        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                for (Vec3 pos : spawnPositions) {
                    double y = pos.y + 20;
                    LargeFireball fireball = new LargeFireball(world, entity, new Vec3(0, -1.0, 0),  entity instanceof EnderDragon ? 5 : 2 + (this.level / 200));
                    fireball.setPos(pos.x, y, pos.z);
                    world.addFreshEntity(fireball);
                    world.sendParticles(ParticleTypes.FLAME, pos.x, y, pos.z, 20, 0.5, 0.5, 0.5, 0.1);
                }
            }
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
