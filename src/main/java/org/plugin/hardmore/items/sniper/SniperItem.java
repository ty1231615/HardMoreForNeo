package org.plugin.hardmore.items.sniper;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.projectiles.bullet.BulletProjectile;
import org.plugin.hardmore.entities.projectiles.bullet.SniperBullet;
import org.plugin.hardmore.items.GunItem;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class SniperItem extends Item implements GeoItem, GunItem<SniperBullet> {

    protected static final RawAnimation SHOOT_ANIM = RawAnimation.begin().thenPlay("animation.sniper.shoot");
    protected static final RawAnimation RELOAD_ANIM = RawAnimation.begin().thenPlay("animation.sniper.reload");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SniperItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 2000;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this, "predicate", state -> PlayState.STOP)
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler<>())
                .triggerableAnim("shoot", SHOOT_ANIM)
                .triggerableAnim("reload", RELOAD_ANIM));
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private SniperRenderer renderer;
            @Override
            public @NotNull SniperRenderer getGeoItemRenderer() {
                if (this.renderer == null)
                    this.renderer = new SniperRenderer();
                return this.renderer;
            }
        });
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getMaxDamage() - stack.getDamageValue() <= 1) {
            if (level instanceof ServerLevel serverLevel) {
                this.Reload(stack, serverLevel, player);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        if (level.isClientSide) {
            level.playSound(player, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public @NotNull UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPYGLASS;
    }

    @Override
    public void Reload(ItemStack stack, ServerLevel level, LivingEntity entity) {
        if (stack != null && !stack.isEmpty()) {
            try {
                triggerAnim(entity, GeoItem.getOrAssignId(stack, level), "predicate", "reload");
            } catch (Throwable ignored) { }
        }
        stack.setDamageValue(0);
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(this, GetReloadTime());
        }
        entity.stopUsingItem();
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        this.Fire(stack, level, entity, timeLeft);
        if (level.isClientSide) {
            level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.SPYGLASS_STOP_USING, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public RawAnimation GetReloadAnimation() {
        return RELOAD_ANIM;
    }

    @Override
    public RawAnimation GetFireAnimation() {
        return SHOOT_ANIM;
    }

    @Override
    public int GetReloadTime() {
        return 30;
    }

    @Override
    public SniperBullet Fire(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        SniperBullet bullet = new SniperBullet(ModEntities.BULLET_PROJECTILE.get(), level);
        bullet.setBaseDamage(18);
        bullet.setOwner(entity);
        bullet.setPos(entity.getX(), entity.getEyeY(), entity.getZ());
        
        // 構え時間に応じたブレ（Inaccuracy）を計算
        // プレイヤーの場合は最大20.0、時間が経つほど収束する
        // モブ（スケルトン等）の場合は最初から高い命中精度（2.0）を持たせる
        float inaccuracy = (entity instanceof Player) 
            ? Math.max(0.0F, 20F - (this.getUseDuration(stack, entity) - timeLeft))
            : 5.0F;

        // 体の向き（getYRot）ではなく、頭の向き（getYHeadRot）を使用して発射する
        bullet.shootFromRotation(entity, entity.getXRot(), entity.getYHeadRot(), 0.0F, 12.0F, inaccuracy);

        if (!level.isClientSide) {
            level.addFreshEntity(bullet);
        }

        level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, entity.getSoundSource(), 5.0F, level.getRandom().nextFloat() - 0.8F);

        double strength = 0.5D;
        Vec3 look = entity.getLookAngle();
        entity.push(-look.x * strength, 0.05D, -look.z * strength);

        if (entity instanceof Player player) {
            player.setXRot(player.getXRot() - 7.0F);
            player.getCooldowns().addCooldown(this, this.GetReloadTime());
            stack.setDamageValue(stack.getDamageValue() + 1);
            player.awardStat(Stats.ITEM_USED.get(this));
        }

        if (level instanceof ServerLevel world) {
            if (stack != null && !stack.isEmpty()) {
                try {
                    triggerAnim(entity, GeoItem.getOrAssignId(stack, world), "predicate", "shoot");
                } catch (Throwable ignored) { }
            }
        }

        return bullet;
    }
}
