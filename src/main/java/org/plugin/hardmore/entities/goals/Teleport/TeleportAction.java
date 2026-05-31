package org.plugin.hardmore.entities.goals.Teleport;

import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.AbstractSkill;
import org.plugin.hardmore.entities.goals.derivative.RangedSkill;
import org.plugin.hardmore.entities.goals.simpleAction.Teleport;

public class TeleportAction extends RangedSkill {

    public Teleport DELTA;

    public TeleportAction(Mob self, double activeRange, double probability, int activeTime, int additionCooltime, Teleport delta) {
        super(self, activeRange, probability, activeTime, additionCooltime);
        this.DELTA = delta;
    }

    @Override
    public void start() {
        DELTA.action(self.getTarget());
    }

}
