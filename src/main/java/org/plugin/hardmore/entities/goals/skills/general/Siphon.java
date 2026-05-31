package org.plugin.hardmore.entities.goals.skills.general;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
public class Siphon<Option extends ActionTaskOption<SkillHandler, Mob, LivingEntity>> extends AbstractSkill {
    private final TaskHandler<Option, TaskState> handler;

    public Siphon(Mob self, double probability, int activeTime, int additionCooltime, TaskHandler<Option, TaskState> handler) {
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
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 1.5F);
                entity.getPersistentData().putInt("hardmore_siphon_active", duration);
                entity.getPersistentData().putInt("hardmore_siphon_level", this.level);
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
        if (self.getPersistentData().contains("hardmore_siphon_active")) {
            int ticks = self.getPersistentData().getInt("hardmore_siphon_active");
            if (ticks > 0) {
                if (self.level() instanceof ServerLevel world) {
                    // 赤い吸い取るようなパーティクル
                    world.sendParticles(ParticleTypes.DAMAGE_INDICATOR, self.getX(), self.getY() + 1.0, self.getZ(), 2, 0.3, 0.5, 0.3, 0.02);
                    world.sendParticles(ParticleTypes.REVERSE_PORTAL, self.getX(), self.getY() + 1.0, self.getZ(), 3, 0.4, 0.6, 0.4, 0.05);
                    
                    if (ticks % 20 == 0) {
                        world.playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.CONDUIT_ATTACK_TARGET, SoundSource.HOSTILE, 0.5F, 0.7F);
                    }
                }
                self.getPersistentData().putInt("hardmore_siphon_active", ticks - 1);
            } else {
                self.getPersistentData().remove("hardmore_siphon_active");
                self.getPersistentData().remove("hardmore_siphon_level");
            }
        }
    }

    @SubscribeEvent
    public static void onDamageDealt(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof Mob attacker && attacker.getPersistentData().contains("hardmore_siphon_active")) {
            int ticks = attacker.getPersistentData().getInt("hardmore_siphon_active");
            if (ticks > 0) {
                int siphonLevel = attacker.getPersistentData().getInt("hardmore_siphon_level");
                float damage = event.getNewDamage();
                // 与えたダメージの一定割合（レベルに応じて増加、10% + level*1%）を回復に回す
                float siphonRate = 0.1F + (siphonLevel * 0.01F);
                int healAmount = (int)(damage * siphonRate);
                
                if (healAmount > 0) {
                    // 再生レベル6 (amplifier 5) で回復。時間は回復量に比例。
                    // 1秒(20tick)につき amplifier+1 回復するので、amplifier 5なら1秒に6回復
                    int regenDuration = (int)((healAmount / 6.0F) * 20.0F);
                    if (regenDuration < 20) regenDuration = 20; // 最低1秒
                    
                    attacker.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenDuration, 5, false, true));
                    
                    if (attacker.level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY() + 2.0, attacker.getZ(), 3, 0.5, 0.5, 0.5, 0.1);
                    }
                }
            }
        }
    }
}
