package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.entities.goals.TaskHandler;
import org.plugin.hardmore.entities.task.FrameTask;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;
import org.plugin.hardmore.entities.task.TaskType;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.entities.task.option.ActionTaskOption;

import java.util.Objects;

@EventBusSubscriber(modid = Hardmore.MODID)
public class StaticCharge<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public StaticCharge(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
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
        int duration = 150 + (level / 2);

        line.addTask(new FrameTask<>(opt -> {
            Mob entity = opt.EntitySupplier().get();
            if (entity != null && entity.level() instanceof ServerLevel world) {
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.5F, 1.5F);
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 2.0F);
                entity.getPersistentData().putInt("hardmore_static_charge", duration);
                entity.getPersistentData().putInt("hardmore_static_charge_level", this.level);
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
        if (self.getPersistentData().contains("hardmore_static_charge")) {
            int ticks = self.getPersistentData().getInt("hardmore_static_charge");
            if (ticks > 0) {
                if (self.level() instanceof ServerLevel world) {
                    // 周囲に電気火花を散らす
                    world.sendParticles(ParticleTypes.ELECTRIC_SPARK, self.getX(), self.getY() + 1.0, self.getZ(), 3, 0.3, 0.5, 0.3, 0.02);
                    // 青白いオーラのようなパーティクル
                    world.sendParticles(ParticleTypes.GLOW, self.getX(), self.getY() + 1.0, self.getZ(), 1, 0.4, 0.6, 0.4, 0.0);
                    
                    if (ticks % 10 == 0) {
                        world.playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.BEE_STING, SoundSource.HOSTILE, 0.5F, 1.2F);
                    }
                }
                self.getPersistentData().putInt("hardmore_static_charge", ticks - 1);
            } else {
                self.getPersistentData().remove("hardmore_static_charge");
                self.getPersistentData().remove("hardmore_static_charge_level");
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (org.plugin.hardmore.utility.DamageRecursionTracker.shouldIgnore(event.getSource())) return;

        LivingEntity entity = event.getEntity();
        if (entity.getPersistentData().contains("hardmore_static_charge") && event.getSource().getEntity() instanceof LivingEntity attacker && !attacker.is(entity)) {
            int ticks = entity.getPersistentData().getInt("hardmore_static_charge");
            if (ticks > 0 && entity.level() instanceof ServerLevel level) {
                org.plugin.hardmore.utility.DamageRecursionTracker.handle(() -> {
                    int chargeLevel = entity.getPersistentData().getInt("hardmore_static_charge_level");
                    LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
                    if (lightning != null) {
                        lightning.setPos(attacker.getX(), attacker.getY(), attacker.getZ());
                        lightning.setVisualOnly(true);
                        level.addFreshEntity(lightning);
                    }
                    // 反撃ダメージの底上げと倍率抑制
                    attacker.hurt(level.damageSources().thorns(entity), 3.5F + (chargeLevel * 0.05F));
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), entity.getY(), entity.getZ(), 20, 0.5, 1.0, 0.5, 0.1);
                });
            }
        }
    }
}
