package org.plugin.hardmore.entities.custom.wither;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.plugin.hardmore.utility.Progress;

import java.util.UUID;

public class HealingEndCrystal extends EndCrystal {
    private LivingEntity healTarget;
    private UUID healTargetUUID;
    private double length;
    private float pitch;
    private float yaw;
    private float pitchSpeed;
    private float yawSpeed;
    private Progress healProgress;
    private float healValue;
    private float oldHelath;
    private float BreakDamage;
    private float totalHealed = 0; // これまで回復させた累計HP

    public HealingEndCrystal(EntityType<? extends EndCrystal> p_31037_, Level p_31038_) {
        super(p_31037_, p_31038_);
        this.healProgress = new Progress(0, 100, 1); // Default values
    }

    public HealingEndCrystal(EntityType<? extends EndCrystal> p_31037_, Level p_31038_, Progress healProgress, float heal, float BrokenDamage, LivingEntity target, double length, float pitch, float yaw, float pitchSpeed, float yawSpeed) {
        super(p_31037_, p_31038_);
        this.healProgress = healProgress;
        this.healValue = heal;
        this.healTarget = target;
        if (target != null) {
            this.healTargetUUID = target.getUUID();
        }
        this.length = length;
        this.pitch = pitch;
        this.yaw = yaw;
        this.pitchSpeed = pitchSpeed;
        this.yawSpeed = yawSpeed;
        this.oldHelath = healTarget != null ? healTarget.getHealth() : 0;
        this.BreakDamage = BrokenDamage;
    }

    public LivingEntity getTarget() {
        return this.healTarget;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        if (healTargetUUID != null) {
            nbt.putUUID("HealTargetUUID", healTargetUUID);
        }
        nbt.putDouble("Length", length);
        nbt.putFloat("Pitch", pitch);
        nbt.putFloat("Yaw", yaw);
        nbt.putFloat("PitchSpeed", pitchSpeed);
        nbt.putFloat("YawSpeed", yawSpeed);
        nbt.putFloat("HealValue", healValue);
        nbt.putFloat("OldHealth", oldHelath);
        nbt.putFloat("BreakDamage", BreakDamage);
        nbt.putFloat("TotalHealed", totalHealed);
        
        CompoundTag progressNbt = new CompoundTag();
        progressNbt.putInt("Current", healProgress.getCurrent());
        progressNbt.putInt("Max", healProgress.getMax());
        progressNbt.putInt("Min", healProgress.getMin());
        progressNbt.putInt("Increase", healProgress.getIncrease());
        nbt.put("HealProgress", progressNbt);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.hasUUID("HealTargetUUID")) {
            this.healTargetUUID = nbt.getUUID("HealTargetUUID");
        }
        this.length = nbt.getDouble("Length");
        this.pitch = nbt.getFloat("Pitch");
        this.yaw = nbt.getFloat("Yaw");
        this.pitchSpeed = nbt.getFloat("PitchSpeed");
        this.yawSpeed = nbt.getFloat("YawSpeed");
        this.healValue = nbt.getFloat("HealValue");
        this.oldHelath = nbt.getFloat("OldHealth");
        this.BreakDamage = nbt.getFloat("BreakDamage");
        this.totalHealed = nbt.getFloat("TotalHealed");
        
        if (nbt.contains("HealProgress")) {
            CompoundTag progressNbt = nbt.getCompound("HealProgress");
            this.healProgress = new Progress(
                progressNbt.getInt("Min"),
                progressNbt.getInt("Max"),
                progressNbt.getInt("Increase")
            );
            this.healProgress.setCurrent(progressNbt.getInt("Current"));
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (this.healTarget == null && this.healTargetUUID != null && this.level() instanceof ServerLevel serverLevel) {
            if (serverLevel.getEntity(healTargetUUID) instanceof LivingEntity living) {
                this.healTarget = living;
            }
        }

        if (healTarget != null && healTarget.isAlive()) {
            if (this.oldHelath - BreakDamage > healTarget.getHealth()) {
                if (healTarget.level() instanceof ServerLevel level) {
                    level.explode(null,this.getX(), this.getY(), this.getZ(), 7, Level.ExplosionInteraction.MOB);
                    level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 60, 0, 0, 0, 0.3);
                }
                
                // 破壊時：これまで実際に回復させたHPの50%分のダメージを召喚者に与える（しっぺ返し）
                float backlashDamage = this.totalHealed * 0.5F;
                if (backlashDamage > 0) {
                    healTarget.hurt(healTarget.level().damageSources().magic(), backlashDamage);
                }
                
                this.remove(RemovalReason.KILLED);
                return;
            }
            this.healProgress.next();
            this.xOld = this.getX();
            this.yOld = this.getY();
            this.zOld = this.getZ();

            // 前ティックの角度保存
            this.xRotO = this.getXRot();
            this.yRotO = this.getYRot();

            // 新しい位置を計算
            Vec3 pos = healTarget.getEyePosition(4).add(Vec3.directionFromRotation(this.pitch, this.yaw).scale(this.length));
            this.setPos(pos);
            this.setBeamTarget(healTarget.blockPosition());

            // 角度を更新
            this.pitch += this.pitchSpeed;
            this.yaw += this.yawSpeed;
            if (this.healProgress.isComplete()) {
                float currentHealth = healTarget.getHealth();
                float maxHealth = healTarget.getMaxHealth();
                float actualHeal = Math.min(this.healValue, maxHealth - currentHealth);
                
                if (actualHeal > 0) {
                    healTarget.heal(actualHeal);
                    this.totalHealed += actualHeal; // 実際に回復した量のみを加算
                }
                
                this.oldHelath = healTarget.getHealth();
                this.healProgress.reset();
            }
            this.hasImpulse = true;
        } else {
            if (this.level() instanceof ServerLevel level) {
                // 1.21.1 では kill(Level) ではなく remove(RemovalReason) 等を使うため差し替え
                this.remove(RemovalReason.KILLED);
            }
        }

    }
}
