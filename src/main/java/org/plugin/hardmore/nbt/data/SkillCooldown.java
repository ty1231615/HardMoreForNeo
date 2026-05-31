package org.plugin.hardmore.nbt.data;

import net.minecraft.nbt.CompoundTag;
import org.plugin.hardmore.nbt.IData;

public class SkillCooldown implements IData {

    public static final String ID = "SkillCooldown";

    private int cooldown;

    public SkillCooldown(int cooldown) {
        this.cooldown = cooldown;
    }

    @Override
    public int getValue() {
        return cooldown;
    }

    @Override
    public void setValue(int value) {

    }

    @Override
    public CompoundTag saveNBT() {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt(ID, cooldown);
        return nbt;
    }

    @Override
    public void loadNBT(CompoundTag nbt) {
        if (nbt.contains(ID)) {
            this.cooldown = nbt.getInt(ID);
        }
    }
}
