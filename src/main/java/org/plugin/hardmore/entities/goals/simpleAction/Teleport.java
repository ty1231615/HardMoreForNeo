package org.plugin.hardmore.entities.goals.simpleAction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import org.plugin.hardmore.entities.goals.otherDelta.SimpleParticleDelta;
import org.plugin.hardmore.utility.utility;

import java.util.List;

public class Teleport extends SimpleAction {

    public static final SoundEvent TELEPORT_SOUND = SoundEvents.ENDERMAN_TELEPORT;

    public SimpleParticleDelta fromParticle;
    public SimpleParticleDelta toParticle;
    public SimpleParticleType fromParticleType;
    public SimpleParticleType toParticleType;
    public int rangeX;
    public int rangeY;
    public int rangeZ;

    public Teleport(LivingEntity entity, SimpleParticleDelta fromParticle, SimpleParticleDelta toParticle, SimpleParticleType fromParticleType, SimpleParticleType toParticleType, int rangeX, int rangeY, int rangeZ) {
        super(entity);
        this.fromParticle = fromParticle;
        this.toParticle = toParticle;
        this.fromParticleType = fromParticleType;
        this.toParticleType = toParticleType;
        this.rangeX = rangeX;
        this.rangeY = rangeY;
        this.rangeZ = rangeZ;
    }

    public boolean action(LivingEntity target) {

        ServerLevel world = (ServerLevel) entity.level();

        List<BlockPos> grounds = utility.getGround(world, target.blockPosition(), (int) entity.getEyeHeight(), rangeX, rangeY, rangeZ);

        if (grounds.isEmpty()) {
            return false; // No valid ground positions found
        }

        BlockPos teleportGround = grounds.get(world.random.nextInt(grounds.size()));

        fromParticle.spawn(
                world,
                fromParticleType,
                entity.getEyePosition()
        );

        entity.teleportTo(teleportGround.getX() + 0.5, teleportGround.getY(), teleportGround.getZ() + 0.5);

        toParticle.spawn(
                world,
                toParticleType,
                entity.getEyePosition()
        );

        world.playSound(
                null,
                entity.getX(), entity.getY(), entity.getZ(),
                TELEPORT_SOUND,
                entity.getSoundSource(),
                1.0F,
                1F
        );

        return true;
    }



}
