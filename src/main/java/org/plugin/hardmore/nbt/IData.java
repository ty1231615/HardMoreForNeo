package org.plugin.hardmore.nbt;

import net.minecraft.nbt.CompoundTag;

public interface IData {
    int getValue();
    void setValue(int value);

    CompoundTag saveNBT();
    void loadNBT(CompoundTag nbt);
}
