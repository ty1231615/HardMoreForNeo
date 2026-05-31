package org.plugin.hardmore.items;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.entities.ModEntities;
import org.plugin.hardmore.entities.projectiles.BeamEntity;

import java.util.List;
import java.util.UUID;

public class LastPrismItem extends Item {
    private static final String BEAM_UUID_TAG = "CurrentBeamUUID";
    private static final int CHARGE_TIME = 20;

    public LastPrismItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.5F);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;
        
        int usedTicks = this.getUseDuration(stack, livingEntity) - remainingUseDuration;
        
        if (usedTicks < CHARGE_TIME) {
            // Charging phase
            Vec3 headPos = livingEntity.getEyePosition();
            serverLevel.sendParticles(ParticleTypes.END_ROD, headPos.x, headPos.y, headPos.z, 3, 0.2, 0.2, 0.2, 0.05);
            return;
        }

        // Firing phase
        if (usedTicks == CHARGE_TIME) {
            serverLevel.playSound(null, livingEntity.getX(), livingEntity.getEyeY(), livingEntity.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.0F, 2.0F);
        }

        BeamEntity beam = getOrCreateBeam(serverLevel, livingEntity, stack);
        if (beam != null) {
            // プリズムらしく虹色に色を変化させる
            float hue = (usedTicks % 60) / 60.0F;
            float r = net.minecraft.util.Mth.cos(hue * (float)Math.PI * 2.0F + 0.0F) * 0.5F + 0.5F;
            float g = net.minecraft.util.Mth.cos(hue * (float)Math.PI * 2.0F + 2.0943951F) * 0.5F + 0.5F;
            float b = net.minecraft.util.Mth.cos(hue * (float)Math.PI * 2.0F + 4.1887903F) * 0.5F + 0.5F;
            beam.setBeamColor(r, g, b);
            beam.setRadius(0.2F + (float)Math.sin(usedTicks * 0.5F) * 0.05F);
            beam.setGlow(1.0F);

            Vec3 start = livingEntity.getEyePosition();
            Vec3 look = livingEntity.getLookAngle();
            double maxRange = 64.0;
            Vec3 end = start.add(look.scale(maxRange));

            BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, livingEntity));
            Vec3 actualEnd = blockHit.getLocation();

            beam.setPos(start);
            beam.setTargetPos(actualEnd);
            beam.setLifeTime(5); // Keep alive while ticking

            // Damage Optimization: Segmented search to reduce AABB size
            double distance = start.distanceTo(actualEnd);
            Vec3 dir = actualEnd.subtract(start).normalize();
            java.util.Set<Integer> processedEntities = new java.util.HashSet<>();
            
            // 8ブロックごとのセグメントに分けて検索することで、チェックするチャンク数を最小限に抑える
            for (double d = 0; d < distance; d += 8.0) {
                double currentStep = Math.min(8.0, distance - d);
                Vec3 segmentStart = start.add(dir.scale(d));
                Vec3 segmentEnd = segmentStart.add(dir.scale(currentStep));
                AABB segmentAABB = new AABB(segmentStart, segmentEnd).inflate(1.0);
                
                List<Entity> hitEntities = level.getEntities(livingEntity, segmentAABB);
                for (Entity hit : hitEntities) {
                    if (hit instanceof LivingEntity living && hit.isAlive() && hit != livingEntity && !processedEntities.contains(hit.getId())) {
                        if (hit.getBoundingBox().inflate(0.5).clip(start, actualEnd).isPresent()) {
                            living.hurt(level.damageSources().playerAttack((Player) livingEntity), 2.0F);
                            living.invulnerableTime = 0;
                            processedEntities.add(hit.getId());
                        }
                    }
                }
            }

            if (usedTicks % 10 == 0) {
                serverLevel.playSound(null, livingEntity.getX(), livingEntity.getEyeY(), livingEntity.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.5F, 2.0F);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeLeft) {
        if (!level.isClientSide) {
            level.playSound(null, livingEntity.getX(), livingEntity.getEyeY(), livingEntity.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.5F);
            removeBeam(stack, (ServerLevel) level);
        }
    }

    private BeamEntity getOrCreateBeam(ServerLevel level, LivingEntity owner, ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && customData.contains(BEAM_UUID_TAG)) {
            UUID uuid = customData.copyTag().getUUID(BEAM_UUID_TAG);
            Entity entity = level.getEntity(uuid);
            if (entity instanceof BeamEntity beam && beam.isAlive()) {
                return beam;
            }
        }

        BeamEntity newBeam = new BeamEntity(ModEntities.BEAM.get(), level);
        newBeam.setPos(owner.getEyePosition());
        newBeam.setLifeTime(20);
        level.addFreshEntity(newBeam);
        
        // Update custom data with new UUID
        CompoundTag tag = customData != null ? customData.copyTag() : new CompoundTag();
        tag.putUUID(BEAM_UUID_TAG, newBeam.getUUID());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        
        return newBeam;
    }

    private void removeBeam(ItemStack stack, ServerLevel level) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && customData.contains(BEAM_UUID_TAG)) {
            UUID uuid = customData.copyTag().getUUID(BEAM_UUID_TAG);
            Entity entity = level.getEntity(uuid);
            if (entity != null) {
                entity.discard();
            }
            CompoundTag tag = customData.copyTag();
            tag.remove(BEAM_UUID_TAG);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }
}

