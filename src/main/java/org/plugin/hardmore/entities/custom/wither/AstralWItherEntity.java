package org.plugin.hardmore.entities.custom.wither;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.GeckoLib;
import software.bernie.geckolib.GeckoLibConstants;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.GeoReplacedEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.service.GeckoLibPlatform;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AstralWItherEntity extends WitherBoss implements GeoEntity {

    public final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.vx.idle");
    public final RawAnimation SUMMON_DEPENDENTS_ANIM = RawAnimation.begin().thenLoop("animation.vx.summon_spell");

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 20, 20.0F));
    }

    public AstralWItherEntity(EntityType<? extends WitherBoss> p_31437_, Level p_31438_) {
        super(p_31437_, p_31438_);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this,"default",this::defaultControle).triggerableAnim("summon_dependents", SUMMON_DEPENDENTS_ANIM));
        controllers.add(DefaultAnimations.genericFlyController(this));
    }

    protected <E extends AstralWItherEntity> PlayState defaultControle(final AnimationState<E> event) {

        event.setAndContinue(IDLE_ANIM);

        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    protected boolean shouldPassengersInheritMalus() {
        return false;
    }
}
