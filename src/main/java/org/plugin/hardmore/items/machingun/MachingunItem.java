package org.plugin.hardmore.items.machingun;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.plugin.hardmore.GeckolibCustomUtil.AutoPlayingSoundkeyFrameForItem;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.projectiles.bullet.BulletProjectile;
import org.plugin.hardmore.items.GunItem;
import org.plugin.hardmore.utility.utility;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Objects;
import java.util.function.Consumer;

public class MachingunItem extends Item implements GeoItem, GunItem<BulletProjectile> {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation RELOAD_ANIMATION = RawAnimation.begin().thenPlay("machingun.animation.reload");
    private static final RawAnimation SHOT_ANIMATION = RawAnimation.begin().thenPlay("machingun.animation.shot");
    private @Nullable Entity usingEntity = null;

    public MachingunItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this,"predicate",state -> PlayState.STOP)
                .triggerableAnim("shot",SHOT_ANIMATION));
        controllers.add(new AnimationController<GeoAnimatable>(this,"reloadController",this::reloadController)
                .triggerableAnim("reload",RELOAD_ANIMATION)
                .setSoundKeyframeHandler(new AutoPlayingSoundkeyFrameForItem<>(() -> this.usingEntity)));
    }

    protected <E extends GeoAnimatable> PlayState reloadController(final AnimationState<E> event) {
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public RawAnimation GetReloadAnimation() {
        return RELOAD_ANIMATION;
    }

    @Override
    public RawAnimation GetFireAnimation() {
        return SHOT_ANIMATION;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public int GetReloadTime() {
        return 80;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 2000;
    }

    @Override
    public void Reload(ItemStack stack, ServerLevel level, LivingEntity entity) {
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(this, this.GetReloadTime());
        }
        if (stack != null && !stack.isEmpty()) {
            try {
                triggerAnim(entity, GeoItem.getOrAssignId(stack, level), "reloadController", "reload");
            } catch (Throwable ignored) { }
        }
        stack.setDamageValue(0);
        entity.stopUsingItem();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (isSelected) {
            this.usingEntity = entity;
        } else {
            this.usingEntity = null;
        }
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (livingEntity instanceof Player player) {
            if (player.getCooldowns().isOnCooldown(stack.getItem())) {
                return;
            }
        }
        if (level instanceof ServerLevel Slevel) {
            if (stack.getMaxDamage() - stack.getDamageValue() <= 1) {
                this.Reload(stack,Slevel,livingEntity);
                return;
            }
        }
        this.Fire(stack, level, livingEntity, 0);
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private MachingunRenderer renderer;
            @Override
            public @Nullable GeoItemRenderer<?> getGeoItemRenderer() {
                if (Objects.isNull(renderer)) {
                    this.renderer = new MachingunRenderer();
                }
                return this.renderer;
            }
        });
    }

    @Override
    public BulletProjectile Fire(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        BulletProjectile bullet = new BulletProjectile(ModEntities.BULLET_PROJECTILE.get(), level);
        bullet.setOwner(entity);
        bullet.setBaseDamage(1);
        bullet.setPos(entity.getX(), entity.getEyeY(), entity.getZ());

        // プレイヤーが撃つ場合はブレを0.7に、それ以外（モブ等）は3.0に設定
        float inaccuracy = (entity instanceof Player) ? 0.7F : 3.0F;

        // 体の向き（getYRot）ではなく、頭の向き（getYHeadRot）を使用して発射する
        bullet.shootFromRotation(entity, entity.getXRot(), entity.getYHeadRot(), 0.0F, 10.0F, inaccuracy);

        if (!level.isClientSide) {
            level.addFreshEntity(bullet);
        }

        level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, entity.getSoundSource(), 5.0F, level.getRandom().nextFloat() + 0.8F);

        if (entity instanceof Player player) {
            player.setXRot(player.getXRot() - 1F);
            player.setYRot(player.getYRot() + (utility.random.nextFloat() - 0.5F) * 0.5F);
            stack.setDamageValue(stack.getDamageValue() + 1);
            player.awardStat(Stats.ITEM_USED.get(this));
        }

        if (level instanceof ServerLevel world) {
            if (stack != null && !stack.isEmpty()) {
                try {
                    triggerAnim(entity, GeoItem.getOrAssignId(stack, world), "predicate", "shot");
                } catch (Throwable ignored) { }
            }
        }

        return bullet;
    }
}
