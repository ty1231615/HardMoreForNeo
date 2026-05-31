package org.plugin.hardmore.entities.goals.simpleGoal;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.item.ItemStack;
import org.plugin.hardmore.entities.goals.SkillHandler;
import org.plugin.hardmore.items.sniper.SniperItem;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.utility.utility;
import software.bernie.geckolib.animatable.GeoItem;
























/**
 * UseSniperBehavior: ｹｩ､Νｽｿｨ※ｻ☆(SBL Refactored)
 */
public class UseSniperBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private final Progress scopingProgress = new Progress(0, 20, 1);
    private final Progress shotCount = new Progress(0, 5, 1);
    public final int ShotTimeLeft;
    @Nullable
    private final SkillHandler handler;

    public UseSniperBehavior(E entity, @Nullable SkillHandler handler, int shotTimeLeft) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
this.handler = handler;
        this.ShotTimeLeft = shotTimeLeft;
    }

    public boolean can(E entity) {
        return this.entity.getMainHandItem().getItem() instanceof SniperItem && this.entity.getTarget() != null;
    }

    @Override
    public boolean canUse() {
        ServerLevel level = (ServerLevel) this.entity.level();
        if (this.entity.getTarget() == null) return false;
        LivingEntity target = this.entity.getTarget();
        boolean result = this.can(entity) && utility.random.nextInt(70) == 1 && target != null && this.entity.hasLineOfSight(target);
        if (result && shotCount.isComplete()) {
            shotCount.reset();
            ItemStack stack = this.entity.getMainHandItem();
            if (stack.getItem() instanceof SniperItem sniper) {
                sniper.triggerAnim(entity, GeoItem.getOrAssignId(stack, level), "predicate", "reload");
                this.entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 5, true, false));
                return false;
            }
        }
        return result;
    }

    @Override
    public void start() {
        if (Objects.nonNull(this.handler)) {
            this.handler.stop();
            this.entity.getNavigation().stop();
        }
        this.entity.level().playSound(null, this.entity.getX(), this.entity.getEyeY(), this.entity.getZ(), SoundEvents.COPPER_DOOR_OPEN, this.entity.getSoundSource(), 5.0F, 0.7F);
    }

    @Override
    public boolean canContinueToUse() {
        return can(entity) && !scopingProgress.isComplete();
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.entity.level();
        scopingProgress.next();
        this.entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 5, true, false));
        LivingEntity target = this.entity.getTarget();
        if (target != null) {
            this.entity.getLookControl().setLookAt(target, 0.02F, 0.02F);
            this.entity.yBodyRot = this.entity.getYHeadRot();
            this.entity.setYRot(this.entity.getYHeadRot());
            if (scopingProgress.isComplete()) {
                ItemStack sniper = this.entity.getMainHandItem();
                sniper.releaseUsing(level, entity, sniper.getUseDuration(entity) - this.ShotTimeLeft);
                shotCount.next();
            }
        }
    }

    @Override
    public void stop() {
        scopingProgress.reset();
    }
}