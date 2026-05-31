package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.projectiles.HardShulkerBullet;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.utility.Progress;

public class ShulkerChaosBullet<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public ShulkerChaosBullet(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
        super(self, probability, activeTime, additionCooltime, 64.0);
        this.handler = handler;
    }

    @Override
    public void start() {
        LivingEntity target = this.self.getTarget();
        if (target == null) return;
        this.ticking = true;

        TaskLine<Option, TaskState> line = new TaskLine<>();
        int bulletCount = this.self.getRandom().nextInt(3);

        FrameTask<Option, TaskState> shootTask = new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            LivingEntity tgt = entity.getTarget();
            if (tgt != null && entity.level() instanceof ServerLevel world) {
                HardShulkerBullet bullet = new HardShulkerBullet(ModEntities.HARD_SHULKER_BULLET.get(), world);
                bullet.setOwner(entity);
                
                // Adjust spawn position to be outside the Shulker's shell
                // Move spawn point 0.5 blocks in the entity's facing direction + random offset
                Vec3 facingDir = Vec3.atLowerCornerOf(entity.getDirection().getNormal());
                Vec3 spawnPos = entity.position().add(0, 0.5, 0).add(facingDir.scale(0.6));
                
                // Add a small random spread to the spawn position to prevent stacking
                spawnPos = spawnPos.add((world.random.nextDouble() - 0.5) * 0.3, (world.random.nextDouble() - 0.5) * 0.3, (world.random.nextDouble() - 0.5) * 0.3);
                bullet.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                
                bullet.setTarget(tgt);
                
                // Randomly choose bullet type
                int typeRoll = world.random.nextInt(100);
                if (typeRoll < 15) {
                    bullet.setBulletType(HardShulkerBullet.Type.LACERATION);
                    bullet.setTarget(tgt);
                } else if (typeRoll < 90 && typeRoll >= 75) {
                    // Clone bullet: has target for slight homing
                    bullet.setBulletType(HardShulkerBullet.Type.CLONE);
                    bullet.setTarget(tgt);
                } else {
                    bullet.setTarget(tgt);
                    if (typeRoll < 30) bullet.setBulletType(HardShulkerBullet.Type.INFESTED);
                    else if (typeRoll < 45) bullet.setBulletType(HardShulkerBullet.Type.WEAKNESS);
                    else if (typeRoll < 60) bullet.setBulletType(HardShulkerBullet.Type.POISON);
                    else if (typeRoll < 75) bullet.setBulletType(HardShulkerBullet.Type.SLAM);
                    else bullet.setBulletType(HardShulkerBullet.Type.NORMAL);
                }

                // Randomize initial direction (focused on the outward direction)
                // Using a narrower cone to ensure they fly away from the block the shulker is attached to
                double yawBase = entity.getYRot();
                double pitchBase = entity.getXRot();
                
                // Create a random vector in a cone around the facing direction
                double spread = 40.0;
                double yaw = yawBase + (world.random.nextDouble() - 0.5) * spread * 2;
                double pitch = pitchBase - 20.0 + (world.random.nextDouble() - 0.5) * spread; // Slightly upwards relative to facing
                
                float f = -((float)pitch) * ((float)Math.PI / 180F);
                float f1 = (float)Math.sin(f);
                float f2 = (float)Math.cos(f);
                float f3 = (float)yaw * ((float)Math.PI / 180F);
                float f4 = (float)Math.sin(f3);
                float f5 = (float)Math.cos(f3);
                Vec3 launchDir = new Vec3((double)(f4 * f2), (double)(-f1), (double)(f5 * f2)).normalize();
                
                // Ensure launch direction isn't pointing back into the attachment block
                if (launchDir.dot(facingDir) < 0) {
                    launchDir = launchDir.subtract(facingDir.scale(2.0 * launchDir.dot(facingDir))).normalize();
                }
                
                bullet.setDeltaMovement(launchDir.scale(0.4));

                // Note: ShulkerBullet logic is complex due to internal target handling.
                // For now, we spawn it and hope it behaves enough like a ShulkerBullet.
                world.addFreshEntity(bullet);
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SHULKER_SHOOT, SoundSource.HOSTILE, 1.0F, 1.0F);
            }
            return TaskState.REPEAT;
        }, TaskType.AFTER_STANDING, 0);

        shootTask.setRepeat(new Progress(0, bulletCount * 5, 5));
        line.addTask(shootTask);

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }
}
