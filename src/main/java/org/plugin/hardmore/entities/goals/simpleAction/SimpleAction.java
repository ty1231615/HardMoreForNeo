package org.plugin.hardmore.entities.goals.simpleAction;

import net.minecraft.world.entity.LivingEntity;

public class SimpleAction {

    public LivingEntity entity;

    public SimpleAction(LivingEntity entity) {
        this.entity = entity;
    }

    public boolean action() { return true; }

}
