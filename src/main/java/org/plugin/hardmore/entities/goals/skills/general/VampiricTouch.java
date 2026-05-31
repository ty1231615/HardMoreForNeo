package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Objects;

@EventBusSubscriber(modid = Hardmore.MODID)
public class VampiricTouch<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public VampiricTouch(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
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
        int duration = 200 + (level * 2);

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WITCH_CELEBRATE, SoundSource.HOSTILE, 1.0F, 0.5F);
                entity.getPersistentData().putInt("hardmore_vampiric_touch", duration);
                entity.getPersistentData().putInt("hardmore_vampiric_touch_level", this.level);
            }
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 5));

        line.addTask(new FrameTask<>(opt -> {
            this.ticking = false;
            return TaskState.SUCCESS;
        }, TaskType.AFTER_STANDING, 0));

        this.handler.addTaskLine(line);
    }

    @Override
    public void tick() {
        if (!baseRule()) return;
        if (self.getPersistentData().contains("hardmore_vampiric_touch")) {
            int ticks = self.getPersistentData().getInt("hardmore_vampiric_touch");
            if (ticks > 0) {
                if (self.level() instanceof ServerLevel world) {
                    world.sendParticles(ParticleTypes.ENCHANTED_HIT, self.getX(), self.getY() + 1.0, self.getZ(), 2, 0.3, 0.5, 0.3, 0.02);
                }
                self.getPersistentData().putInt("hardmore_vampiric_touch", ticks - 1);
            } else {
                self.getPersistentData().remove("hardmore_vampiric_touch");
                self.getPersistentData().remove("hardmore_vampiric_touch_level");
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            if (attacker.getPersistentData().contains("hardmore_vampiric_touch")) {
                int level = attacker.getPersistentData().getInt("hardmore_vampiric_touch_level");
                float healAmount = event.getNewDamage() * (0.1F + (level * 0.02F));
                attacker.heal(healAmount);
                if (attacker.level() instanceof ServerLevel levelWorld) {
                    levelWorld.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY() + attacker.getBbHeight(), attacker.getZ(), 3, 0.2, 0.2, 0.2, 0.1);
                }
            }
        }
    }
}
