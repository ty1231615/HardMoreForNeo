package org.plugin.hardmore.mixins;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Shulker.class)
public interface ShulkerAccessor {
    @Invoker("teleportSomewhere")
    boolean invokeTeleportSomewhere();

    @Invoker("setAttachFace")
    void invokeSetAttachFace(Direction direction);

    @Accessor("DATA_ATTACH_FACE_ID")
    static net.minecraft.network.syncher.EntityDataAccessor<Direction> getAttachedFaceAccessor() {
        throw new UnsupportedOperationException();
    }

    @Accessor("clientSideTeleportInterpolation")
    void setClientSideTeleportInterpolation(int value);

    @Accessor("DATA_COLOR_ID")
    static net.minecraft.network.syncher.EntityDataAccessor<Byte> getColorIdAccessor() {
        throw new UnsupportedOperationException();
    }

    @Accessor("clientSideTeleportInterpolation")
    int getClientSideTeleportInterpolation();

    @Accessor("clientOldAttachPosition")
    void setClientOldAttachPosition(net.minecraft.core.BlockPos pos);

    @Accessor("clientOldAttachPosition")
    net.minecraft.core.BlockPos getClientOldAttachPosition();
}
