package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.projectiles.MissileEntity;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.utility.Progress;

public class MissileBarrage<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;
    private int minMissiles = -1;
    private int maxMissiles = -1;

    public MissileBarrage(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime, 64.0);
        this.handler = handler;
    }

    public MissileBarrage(Mob self, double probability, int activeTime, int additionCooltime, int minMissiles, int maxMissiles, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime, 64.0);
        this.handler = handler;
        this.minMissiles = minMissiles;
        this.maxMissiles = maxMissiles;
    }

    @Override
    public void start() {
        LivingEntity target = this.self.getTarget();
        if (target == null) return;
        this.ticking = true;

        TaskLine<Option, TaskState> line = new TaskLine<>();

        int missileCount;
        if (minMissiles > 0 && maxMissiles > 0) {
            missileCount = minMissiles + this.self.getRandom().nextInt(maxMissiles - minMissiles + 1);
        } else {
            // Level determines missile count. E.g., Level 1 = 3 missiles, Level 100 = 13 missiles
            int level = this.self.getTags().stream().filter(t -> t.startsWith("hardmore_boss_level_")).mapToInt(t -> Integer.parseInt(t.substring("hardmore_boss_level_".length()))).findFirst().orElse(1);
            missileCount = 3 + (level / 10);
        }

        FrameTask<Option, TaskState> fireTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity tgt = entity.getTarget();
            if (tgt != null && entity.level() instanceof net.minecraft.server.level.ServerLevel world) {
                MissileEntity missile = new MissileEntity(ModEntities.MISSILE.get(), world);
                missile.setPos(entity.getX(), entity.getY() + entity.getBbHeight() * 0.8, entity.getZ());
                missile.setTarget(tgt);
                missile.setExplosionPower(0.5F + (level * 0.05F));
                missile.setHomingDelay(20); // 1 second of delay where it flies up/out

                // Spread out horizontally and upwards
                double vx = (world.random.nextDouble() - 0.5) * 1.5;
                double vy = 1.0 + world.random.nextDouble();
                double vz = (world.random.nextDouble() - 0.5) * 1.5;
                missile.setDeltaMovement(new Vec3(vx, vy, vz));

                world.addFreshEntity(missile);
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SHULKER_SHOOT, SoundSource.HOSTILE, 2.0F, (world.random.nextFloat() - world.random.nextFloat()) * 0.2F + 1.0F);
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);

        // Fire one missile every 5 ticks until count is reached
        fireTask.setRepeat(new Progress(0, missileCount * 5, 5));

        line.addTask(fireTask);

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
