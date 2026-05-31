package org.plugin.hardmore.entities.goals.derivative;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.AbstractSkill;

public class RangedSkill extends AbstractSkill {

    public double activeRange;

    protected RangedSkill(Mob entity , double activeRange, double probability, int activeTime, int additionCooltime) {
        super(entity ,probability, activeTime, additionCooltime);
        this.activeRange = activeRange;
    }

    @Override
    public boolean canUse() {
        if (super.canUse()) {
            LivingEntity Target = self.getTarget();
            float range = self.distanceTo(Target);
            return range < activeRange;
        }
        return false;
    }
}
