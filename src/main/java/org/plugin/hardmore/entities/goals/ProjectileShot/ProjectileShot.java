package org.plugin.hardmore.entities.goals.ProjectileShot;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.projectiles.HomingBulletEntity;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.utility.record.ParticleSettings;
import org.plugin.hardmore.utility.record.SoundRecord;

import java.util.function.Supplier;

public class ProjectileShot<T extends Projectile> extends RangedSkill {

    public final Progress shotCount;
    public final Progress shotProgress;
    private float velocity;
    private float inaccuracy;
    protected Supplier<T> supplier;
    private final SoundRecord soundRecord;
    private final ParticleSettings particleSettings;
    private boolean shotCountScaling = true;

    public ProjectileShot(Mob entity, double activeRange, double probability, int activeTime, int additionCooltime, Progress count, Progress shotProgress, Supplier<T> supplier, float velocity, float inaccuracy, @Nullable SoundRecord soundRecord, @Nullable ParticleSettings particleSettings) {
        super(entity, activeRange, probability, activeTime, additionCooltime);
        this.shotCount = count;
        this.shotProgress = shotProgress;
        this.velocity = velocity;
        this.inaccuracy = inaccuracy;
        this.supplier = supplier;
        this.soundRecord = soundRecord;
        this.particleSettings = particleSettings;
    }

    public void shot(ServerLevel world, LivingEntity shooter) {
        T shotProjectile = this.supplier.get();

        shotProjectile.setOwner(shooter);
        
        // エンダードラゴンの場合は物理的な頭の位置から発射するように調整
        if (shooter instanceof EnderDragon dragon) {
            Vec3 headPos = dragon.head.position();
            // 顔の向きに合わせて少し前方にオフセット (セルフヒット防止)
            Vec3 spawnPos = headPos.add(dragon.getLookAngle().scale(2.5));
            shotProjectile.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        } else {
            shotProjectile.setPos(shooter.getEyePosition());
        }

        LivingEntity target = self.getTarget();

        boolean isHoming = false;
        if (shotProjectile instanceof HomingBulletEntity homingBullet) {
            homingBullet.setTarget(target);
            isHoming = true;
        }

        if (!isHoming) {
            if (target != null) {
                Vec3 direction = target.getEyePosition().subtract(shotProjectile.position());
                shotProjectile.shoot(direction.x, direction.y, direction.z, this.velocity, this.inaccuracy);
            } else {
                shotProjectile.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, this.velocity, this.inaccuracy);
            }
        }

        world.addFreshEntity(shotProjectile);

        if (soundRecord != null) {
            world.playSound(
                    null,
                    self.getX(),
                    self.getEyeY(),
                    self.getZ(),
                    soundRecord.event(),
                    soundRecord.source(),
                    soundRecord.volume(),
                    soundRecord.pitch()
            );
        }

        if (particleSettings != null) {
            world.sendParticles(
                    particleSettings.type(),
                    self.getX(),
                    self.getEyeY(),
                    self.getZ(),
                    particleSettings.count(),
                    particleSettings.dx(),
                    particleSettings.dy(),
                    particleSettings.dz(),
                    particleSettings.speed()
            );
        }
    }

    @Override
    public boolean canUse() {
        return super.canUse() && this.InSight(this.self.getTarget());
    }

    public ProjectileShot<T> setShotCountScaling(boolean scale) {
        this.shotCountScaling = scale;
        return this;
    }

    private Integer baseShotInterval = null;
    private Integer baseShotCount = null;

    @Override
    protected void onLevelSet() {
        if (baseShotInterval == null) baseShotInterval = shotProgress.getMax();
        if (baseShotCount == null) baseShotCount = shotCount.getMax();

        // 5レベルごとに1ティック短縮、最低1ティック
        int intervalReduction = this.level / 50;
        shotProgress.setMax(Math.max(1, baseShotInterval - intervalReduction));

        // 10レベルごとに1発追加 (フラグが有効な場合のみ)
        if (shotCountScaling) {
            int extraShots = this.level / 10;
            shotCount.setMax(baseShotCount + extraShots);
        } else {
            shotCount.setMax(baseShotCount);
        }
    }

    @Override
    public void start() {
        shotProgress.reset();
        shotCount.reset();
        this.ticking = true;
    }

    @Override
    public void tick() {
        shotProgress.next();
        if (shotProgress.isComplete()) {
            shotProgress.reset();
            if (this.self.level() instanceof ServerLevel level) {
                shot(level,this.self);
            }
            shotCount.next();
            if (shotCount.isComplete()) {
                this.ticking = false;
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return baseRule() && !shotCount.isComplete();
    }

    @Override
    public void stop() {
        super.stop();
    }
}
