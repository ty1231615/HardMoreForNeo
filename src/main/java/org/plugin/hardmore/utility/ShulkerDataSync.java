package org.plugin.hardmore.utility;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.Shulker;
import java.util.Optional;
import java.util.UUID;

/**
 * Mixinクラス外で EntityDataAccessor を管理するためのブリッジクラス。
 * Mixin内で public static なメソッドを持つことができない制約を回避するために使用。
 */
public class ShulkerDataSync {
    public static final EntityDataAccessor<Boolean> DATA_PSEUDO_RIDING_ID = SynchedEntityData.defineId(Shulker.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Optional<UUID>> DATA_PSEUDO_RIDING_OWNER_ID = SynchedEntityData.defineId(Shulker.class, EntityDataSerializers.OPTIONAL_UUID);
}
