package org.plugin.hardmore.GeckolibCustomUtil;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.keyframe.event.SoundKeyframeEvent;
import software.bernie.geckolib.util.ClientUtil;

import java.util.Objects;
import java.util.function.Supplier;

public class AutoPlayingSoundkeyFrameForItem<A extends GeoAnimatable, E extends Entity> implements AnimationController.SoundKeyframeHandler<A> {

    private final Supplier<E> usingEntitySupplier;

    public AutoPlayingSoundkeyFrameForItem(Supplier<E> usingEntitySupplier) {
        this.usingEntitySupplier = usingEntitySupplier;
    }
    @Override
    public void handle(SoundKeyframeEvent<A> event) {

        String[] segments = event.getKeyframeData().getSound().split("\\|");

        ResourceLocation rl = ResourceLocation.tryParse(segments[0]);
        if (rl == null) return;
        var sound = BuiltInRegistries.SOUND_EVENT.get(rl);
        if (sound == null) return;

        Entity entity = this.usingEntitySupplier.get();
        Vec3 position = entity != null ? entity.position() : event.getAnimatable() instanceof BlockEntity blockEntity ? blockEntity.getBlockPos().getCenter() : null;

        if (Objects.nonNull(entity) && entity.level() instanceof ServerLevel level) {
            float volume = segments.length > 1 ? Float.parseFloat(segments[1]) : 1;
            float pitch = segments.length > 2 ? Float.parseFloat(segments[2]) : 1;
            SoundSource source = entity instanceof Enemy ? SoundSource.HOSTILE : SoundSource.NEUTRAL;

            level.playSound(null, position.x, position.y, position.z, sound, source, volume, pitch);
        }
    }
}
