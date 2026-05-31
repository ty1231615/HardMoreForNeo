package org.plugin.hardmore.mixins;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Witch.class)
public abstract class WitchMixin extends LivingEntity {
    @Shadow private int usingTime;

    protected WitchMixin(EntityType<? extends LivingEntity> p_20966_, Level p_20967_) {
        super(p_20966_, p_20967_);
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void onAiStep(CallbackInfo ci) {
        if (!this.level().isClientSide && this.isAlive()) {
            if (this.isDrinkingPotion()) {
                // ポーションを飲む速度を上げる (通常の2倍の速度でカウンターを減らす)
                if (this.usingTime > 0) {
                    this.usingTime--;
                }
            } else if (this.random.nextFloat() < 0.05F) { // 飲んでいない時に確率でチェック
                hardmore$tryApplyBuffs();
            }
        }
    }

    @Shadow public abstract void performRangedAttack(LivingEntity p_34149_, float p_34150_);

    @Inject(method = "performRangedAttack", at = @At("RETURN"))
    private void onPerformRangedAttack(LivingEntity target, float velocity, CallbackInfo ci) {
        if (this.level().isClientSide) return;

        // 追加で2つのポーションを投擲（合計3つ）
        for (int i = 0; i < 2; i++) {
            double spread = 0.3; // 拡散の強さ
            double dx = (this.random.nextDouble() - 0.5) * spread;
            double dy = (this.random.nextDouble() - 0.5) * spread;
            double dz = (this.random.nextDouble() - 0.5) * spread;

            Vec3 targetPos = target.position().add(0, target.getEyeHeight(), 0);
            Vec3 dir = targetPos.subtract(this.position().add(0, this.getEyeHeight(), 0)).normalize();
            
            net.minecraft.world.entity.projectile.ThrownPotion thrownpotion = new net.minecraft.world.entity.projectile.ThrownPotion(this.level(), this);
            
            // 追加ポーションはランダムな種類を選択
            ItemStack potionStack;
            int r = this.random.nextInt(6);
            potionStack = switch (r) {
                case 0 -> hardmore$createCustomPotion(Items.SPLASH_POTION, MobEffects.MOVEMENT_SLOWDOWN, 600, 0);
                case 1 -> hardmore$createCustomPotion(Items.SPLASH_POTION, MobEffects.POISON, 600, 0);
                case 2 -> hardmore$createCustomPotion(Items.SPLASH_POTION, MobEffects.WEAKNESS, 600, 0);
                case 3 -> hardmore$createCustomPotion(Items.SPLASH_POTION, MobEffects.INFESTED, 200, 0);
                case 4 -> hardmore$createCustomPotion(Items.SPLASH_POTION, org.plugin.hardmore.effects.ModEffects.laceration, 400, 0); // 裂傷
                default -> hardmore$createCustomPotion(Items.SPLASH_POTION, MobEffects.HARM, 0, 0);
            };

            thrownpotion.setItem(potionStack);
            thrownpotion.setXRot(thrownpotion.getXRot() - 20.0F); 
            // 速度を0.75Fから1.0Fに上げ、上方向へのバイアスを強める
            thrownpotion.shoot(dir.x + dx, dir.y + dy + 0.2, dir.z + dz, 1.0F, 8.0F); 
            
            if (!this.isSilent()) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), net.minecraft.sounds.SoundEvents.WITCH_THROW, this.getSoundSource(), 1.0F, 0.8F + this.random.nextFloat() * 0.4F);
            }
            this.level().addFreshEntity(thrownpotion);
        }
    }

    @Unique
    private boolean isDrinkingPotion() {
        return this.isUsingItem() && this.getUseItem().is(Items.POTION);
    }

    @Unique
    private void hardmore$tryApplyBuffs() {
        if (this.isUsingItem()) return;

        ItemStack potion = ItemStack.EMPTY;

        if (!this.hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
            potion = hardmore$createCustomPotion(Items.POTION, MobEffects.DAMAGE_RESISTANCE, 600, 1);
        } 
        else if (this.getHealth() < this.getMaxHealth() && !this.hasEffect(MobEffects.REGENERATION)) {
            potion = hardmore$createCustomPotion(Items.POTION, MobEffects.REGENERATION, 600, 1);
        }

        if (!potion.isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, potion);
            this.startUsingItem(InteractionHand.MAIN_HAND);
            if (!this.isSilent()) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), net.minecraft.sounds.SoundEvents.WITCH_DRINK, this.getSoundSource(), 1.0F, 0.8F + this.random.nextFloat() * 0.4F);
            }
        }
    }

    @Unique
    private ItemStack hardmore$createCustomPotion(net.minecraft.world.item.Item item, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int duration, int amplifier) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(java.util.Optional.empty(), java.util.Optional.empty(), java.util.List.of(new net.minecraft.world.effect.MobEffectInstance(effect, duration, amplifier))));
        return stack;
    }
}
