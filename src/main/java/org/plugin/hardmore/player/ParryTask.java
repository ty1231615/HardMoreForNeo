package org.plugin.hardmore.player;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.ModAttributes;
import org.plugin.hardmore.utility.DefeatSystemManager;

import net.minecraft.resources.ResourceLocation;

@EventBusSubscriber(modid = Hardmore.MODID)
public class ParryTask extends AbstractActionTask {
    private static final int DURATION = 20; // 1 second
    private static final ResourceLocation PARRY_SLOW_ID = ResourceLocation.fromNamespaceAndPath(Hardmore.MODID, "parry_slowdown");
    private static final AttributeModifier SLOWDOWN_MODIFIER = new AttributeModifier(PARRY_SLOW_ID, -0.9, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final float PARRY_DAMAGE_MULTIPLIER = 0.8f;
    private static final double TOUGHNESS_DAMAGE_RATE = 1.2;
    private static final float KNOCKBACK_STRENGTH = 1.5f;
    
    private boolean parried = false;
    private AbstractActionTask interruptedTask;

    private static final String PARRY_COOLDOWN_KEY = "hardmore_parry_cooldown";
    private static final String LAST_PARRY_SUCCESS_KEY = "hardmore_last_parry_success";
    private static final long COOLDOWN_TICKS = 100; // 5 seconds

    public ParryTask(ServerPlayer player) {
        super(player);
    }

    public ParryTask(ServerPlayer player, AbstractActionTask interruptedTask) {
        super(player);
        this.interruptedTask = interruptedTask;
    }

    @Override
    public boolean canStart() {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof SwordItem)) return false;
        
        long currentTime = player.level().getGameTime();
        long cooldownEnd = player.getPersistentData().getLong(PARRY_COOLDOWN_KEY);
        
        if (currentTime < cooldownEnd) {
            return false;
        }

        long lastAttackTick = player.getPersistentData().getLong("hardmore_last_attack_tick");
        // 攻撃直後の技待機中（7 tick以内）はパリィ不可
        return (currentTime - lastAttackTick) > 7;
    }

    @Override
    public void start() {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.addTransientModifier(SLOWDOWN_MODIFIER);
        }

        // Set initial cooldown (will be cleared if successful)
        player.getPersistentData().putLong(PARRY_COOLDOWN_KEY, player.level().getGameTime() + COOLDOWN_TICKS);

        playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 1.5F);
        sendAnimation("animation.sword.attack.parry.stand");
    }

    @Override
    protected void tickAction() {
        ticks++;
        if (ticks >= DURATION || parried) {
            completeAction();
        }
    }

    @Override
    protected void completeAction() {
        super.completeAction();
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(PARRY_SLOW_ID);
        }
        this.finished = true;
    }

    @SubscribeEvent
    public static void onProjectileImpact(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hitResult && hitResult.getEntity() instanceof ServerPlayer player) {
            AbstractActionTask task = PlayerActionManager.getActiveTask(player);
            long currentTime = player.level().getGameTime();
            long lastSuccess = player.getPersistentData().getLong(LAST_PARRY_SUCCESS_KEY);
            
            // Auto-parry within 5 ticks of success, or manual parry
            if ((currentTime - lastSuccess <= 5) || (task instanceof ParryTask parryTask && !parryTask.isFinished() && !parryTask.parried)) {
                ParryTask parryTask = (task instanceof ParryTask pt) ? pt : new ParryTask(player);
                event.setCanceled(true);
                parryTask.reflectProjectile(event.getProjectile(), null);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        // Prevent infinite recursion: Do not parry thorns or reflection damage
        if (org.plugin.hardmore.utility.DamageRecursionTracker.shouldIgnore(event.getSource())) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            AbstractActionTask task = PlayerActionManager.getActiveTask(player);
            long currentTime = player.level().getGameTime();
            long lastSuccess = player.getPersistentData().getLong(LAST_PARRY_SUCCESS_KEY);

            Entity directSource = event.getSource().getDirectEntity();
            Entity attacker = event.getSource().getEntity();

            // Auto-parry window or manual parry
            if ((currentTime - lastSuccess <= 5) || (task instanceof ParryTask parryTask && !parryTask.isFinished() && !parryTask.parried)) {
                ParryTask parryTask = (task instanceof ParryTask pt) ? pt : new ParryTask(player);
                
                // Projectiles are now handled by onProjectileImpact for better control
                if (!(directSource instanceof net.minecraft.world.entity.projectile.Projectile) && attacker instanceof LivingEntity livingAttacker) {
                    parryTask.performParry(livingAttacker, event);
                }
            }
        }
    }

    private void reflectProjectile(net.minecraft.world.entity.projectile.Projectile projectile, LivingDamageEvent.Pre event) {
        this.parried = true;
        if (event != null) event.setNewDamage(0);

        // Success: Clear cooldown and update last success time
        player.getPersistentData().remove(PARRY_COOLDOWN_KEY);
        player.getPersistentData().putLong(LAST_PARRY_SUCCESS_KEY, player.level().getGameTime());

        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        
        // Reflect projectile
        if (projectile instanceof org.plugin.hardmore.entities.projectiles.HardShulkerBullet hardBullet) {
            Entity originalOwner = hardBullet.getOwner();
            hardBullet.setOwner(player);
            if (originalOwner != null) {
                hardBullet.setTarget(originalOwner);
                // Aim towards the original owner
                Vec3 toOriginalOwner = originalOwner.getEyePosition().subtract(hardBullet.position()).normalize();
                hardBullet.setDeltaMovement(toOriginalOwner.scale(0.6));
            } else {
                hardBullet.shoot(look.x, look.y, look.z, 1.5F, 0.1F);
            }
        } else {
            projectile.setOwner(player);
            projectile.shoot(look.x, look.y, look.z, 1.5F, 0.1F);
        }
        projectile.hurtMarked = true;

        // Visuals & Sound
        level.sendParticles(ParticleTypes.EXPLOSION, projectile.getX(), projectile.getY(), projectile.getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.SHIELD_BLOCK, 1.5F, 1.2F);
        playSound(SoundEvents.ARROW_HIT_PLAYER, 1.0F, 0.5F);

        sendAnimation("animation.attack.parry.smash");
    }

    private void performParry(LivingEntity attacker, LivingDamageEvent.Pre event) {
        this.parried = true;
        event.setNewDamage(0);

        // Success: Clear cooldown and update last success time
        player.getPersistentData().remove(PARRY_COOLDOWN_KEY);
        player.getPersistentData().putLong(LAST_PARRY_SUCCESS_KEY, player.level().getGameTime());

        ServerLevel level = player.serverLevel();
        
        applyDamage(attacker, PARRY_DAMAGE_MULTIPLIER);

        double toughnessDamage = player.getAttributeValue(Attributes.ATTACK_DAMAGE) * TOUGHNESS_DAMAGE_RATE;
        
        net.minecraft.nbt.CompoundTag nbt = attacker.getPersistentData();
        double currentToughness = nbt.getDouble(DefeatSystemManager.NBT_TOUGHNESS_ACCUMULATION);
        double maxToughness = attacker.getAttributeValue(ModAttributes.MAX_TOUGHNESS);
        nbt.putDouble(DefeatSystemManager.NBT_TOUGHNESS_ACCUMULATION, Math.min(maxToughness, currentToughness + toughnessDamage));
        
        Vec3 kb = attacker.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(KNOCKBACK_STRENGTH);
        attacker.setDeltaMovement(kb.x, 0.5, kb.z);
        attacker.hurtMarked = true;

        level.sendParticles(ParticleTypes.EXPLOSION, attacker.getX(), attacker.getY() + 1, attacker.getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.SHIELD_BLOCK, 1.5F, 0.5F);
        playSound(SoundEvents.ANVIL_PLACE, 0.8F, 1.5F);

        sendAnimation("animation.attack.parry.smash");
    }

    @Override
    public float getDamageMultiplier() {
        return PARRY_DAMAGE_MULTIPLIER;
    }

    @Override
    public AbstractActionTask tryDerive(int actionId) {
        if (interruptedTask != null) {
            return interruptedTask.tryDerive(actionId);
        }
        return null;
    }

    @Override
    public String getActionBarMessage() {
        if (interruptedTask != null) {
            return interruptedTask.getActionBarMessage();
        }
        return super.getActionBarMessage();
    }
}
