package org.plugin.hardmore.entities.goals.skills.ArrowRain;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.utility.Progress;

public class ArrowRain extends RangedSkill {

    protected Progress shotProgress;
    public ArrowRainDelta DELTA;

    public ArrowRain(Mob entity, double activeRange, double probability, int additionCooltime, ArrowRainDelta delta) {
        super(entity, activeRange, probability, delta.shotCount + 10, additionCooltime);
        this.DELTA = delta;
    }

    private Integer baseShotCount = null;

    @Override
    protected void onLevelSet() {
        if (baseShotCount == null) baseShotCount = DELTA.shotCount;
        
        // 5レベルごとに1発追加
        DELTA.shotCount = baseShotCount + (this.level / 5);
    }

    @Override
    public void start() {
        shotProgress = new Progress(0, DELTA.shotCount, 1);
    }

    @Override
    public void tick() {

        if (!baseRule()) { return; }

        ItemStack arrowItem = new ItemStack(Items.ARROW);

        if (self.getOffhandItem().getItem() instanceof ArrowItem) {
            arrowItem = self.getOffhandItem();
        }

        int arrowsPerTick = 1 + (this.level / 100); // レベル100ごとに1ティックあたりの発射数増加
        for (int i = 0; i < arrowsPerTick; i++) {
            shot(self, self.getTarget(), arrowItem, self.getMainHandItem(), DELTA);
        }

    }

    @Override
    public boolean canUse() {
        return super.canUse() && InSight(self.getTarget()) && canShoot();
    }

    @Override
    public boolean canContinueToUse() {
        shotProgress.next();
        return !shotProgress.isComplete() && baseRule() && canShoot();
    }

    public boolean canShoot() {
        return self.getMainHandItem().getItem() instanceof BowItem;
    }

    public static void shot(LivingEntity from, LivingEntity to, ItemStack arrowItem, ItemStack firedItem, ArrowRainDelta delta) {
        Level world = from.level();

        Arrow arrow = getArrow(from, arrowItem, firedItem);

        Vec3 FROM = from.getPosition(1);
        Vec3 TO = to.getEyePosition();

        double dx = TO.x - FROM.x;
        double dz = TO.z - FROM.z;
        double dy = TO.y - FROM.y;

        double horizontalDist = Math.sqrt(dx * dx + dz * dz);

        double gravity = from.getAttributeValue(Attributes.GRAVITY); // 0.05D

        double t = horizontalDist / delta.velocity;

        // t: 到達までの秒数（例: 1.0D で20tick）
        double vx = dx / t;
        double vz = dz / t;
        double vy = (dy + 0.5 * gravity * t * t) / t;

        arrow.setDeltaMovement(
                vx + (world.random.nextDouble() - 0.5D) * delta.spread,
                vy + (world.random.nextDouble() - 0.5D) * delta.spread - 0.3, // Adjust for gravity
                vz + (world.random.nextDouble() - 0.5D) * delta.spread
        );

        // 旧 API の Arrow.spawnProjectile が無いため world に直接追加
        if (world instanceof ServerLevel serverLevel) serverLevel.addFreshEntity(arrow);

        world.playSound(
                null,
                from.getX(), from.getY(), from.getZ(),
                SoundEvents.ARROW_SHOOT,
                from.getSoundSource(),
                3.0F, 1.0F + (float) (world.random.nextDouble() * 0.2D)
        );
    }

    private static @NotNull Arrow getArrow(LivingEntity from, ItemStack arrowItem, ItemStack firedItem) {
        Arrow arrow = new Arrow(from.level(), from, arrowItem, firedItem) {

            @Override
            public void tick() {
                super.tick();
                if (this.onGround()) {
                    this.discard(); // 矢が地面に着弾したら消去
                }
            }

            @Override
            protected void onHitEntity(EntityHitResult result) {
                super.onHitEntity(result);
                if (result.getEntity() instanceof LivingEntity target) {
                    target.hurtTime = 0;
                }
            }

        };

        arrow.tickCount = 1200;

        arrow.setCritArrow(true);
        return arrow;
    }

}
