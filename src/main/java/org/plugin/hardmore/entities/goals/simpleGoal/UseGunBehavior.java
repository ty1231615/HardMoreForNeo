package org.plugin.hardmore.entities.goals.simpleGoal;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.plugin.hardmore.items.GunItem;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.utility.utility;
import software.bernie.geckolib.animatable.GeoItem;




















/**
 * UseGunBehavior: ｒｿｨ※ｻ☆(SBL Refactored)
 */
public class UseGunBehavior<E extends Mob> extends Goal {
    protected final E entity;
    public Progress reloadProgress;
    private boolean need_reload = false;
    public Progress randomShotProgress;
    public Progress shotProgres;
    public int probability;
    public int magazineSize;
    public int timeleft;
    public boolean forcus;
    public List<Item> acceptItem;

    public UseGunBehavior(E entity, List<Item> accept, int probability, int maxBullet, int reloadLength, int timeleft, boolean forcus) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
this.probability = probability;
        this.reloadProgress = new Progress(0, reloadLength, 1);
        this.magazineSize = maxBullet;
        this.timeleft = timeleft;
        this.forcus = forcus;
        this.acceptItem = accept;
    }

    public boolean base(E entity) {
        return acceptItem.contains(this.entity.getMainHandItem().getItem()) && 
               this.entity.getTarget() != null && 
               this.entity.getMainHandItem().getItem() instanceof GunItem<?>;
    }

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        LivingEntity target = this.entity.getTarget();
        return utility.random.nextInt(1, probability) == 1 && base(entity) && target != null && this.entity.hasLineOfSight(target);
    }

    @Override
    public void start() {
        this.randomShotProgress = new Progress(0, utility.random.nextInt(1, magazineSize), 1);
        this.shotProgres = new Progress(0, magazineSize, 1);
    }

    @Override
    public boolean canContinueToUse() {
        return ((base(entity) && !this.randomShotProgress.isComplete()) || need_reload) && !this.reloadProgress.isComplete();
    }

    @Override
    public void tick() {

        if (!(this.entity.level() instanceof ServerLevel level)) return;

        if (this.need_reload) {
            this.reloadProgress.next();
            return;
        }

        ItemStack stack = this.entity.getMainHandItem();
        Item item = stack.getItem();
        if (item instanceof GunItem<?> gun) {
            if (gun instanceof GeoItem Agun) {
                if (this.shotProgres.isComplete()) {
                    Agun.triggerAnim(entity, GeoItem.getOrAssignId(stack, level), "reloadController", "reload");
                    this.need_reload = true;
                }

                LivingEntity target = this.entity.getTarget();
                if (Objects.isNull(target)) { return; }

                if (forcus) {
                    this.entity.getLookControl().setLookAt(target, 30.0F, 30.0F);
                    this.entity.yBodyRot = this.entity.getYHeadRot();
                    this.entity.setYRot(this.entity.getYHeadRot());
                }

                Agun.triggerAnim(entity, GeoItem.getOrAssignId(stack, level), "predicate", "shot");
                gun.Fire(stack, level, entity, timeleft);
            }
        }

        this.shotProgres.next();
        this.randomShotProgress.next();
    }

    @Override
    public void stop() {
        this.need_reload = false;
        this.reloadProgress.reset();
    }
}