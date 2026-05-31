package org.plugin.hardmore.entities.goals;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * AutoPathBuilderBehavior: AI for on-the-fly construction and movement for strengthened entities.
 * Improved block breaking for smoother navigation.
 */
public class AutoPathBuilderBehavior<E extends Mob> extends Goal {
    protected final E entity;
    private int buildCooldown;
    private BlockPos miningPos;
    private int miningProgress = -1;
    private int miningTick;
    private int maxMiningTicks;
    private int stuckTicks;
    
    private final List<BlockPos> placedBlocks = new ArrayList<>();
    private final List<BlockPos> protectedAir = new ArrayList<>();

    public AutoPathBuilderBehavior(E entity) {
        this.entity = entity;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.entity.getTarget() == null) return false;
        return this.entity.getTags().contains("hardmore_strengthened");
    }

    @Override
    public void stop() {
        ServerLevel level = (ServerLevel) this.entity.level();
        this.resetMining(level, entity);
        this.stuckTicks = 0;
        this.placedBlocks.clear();
        this.protectedAir.clear();
    }

    private void resetMining(ServerLevel level, E entity) {
        if (this.miningPos != null) {
            level.destroyBlockProgress(this.entity.getId(), this.miningPos, -1);
        }
        this.miningPos = null;
        this.miningProgress = -1;
        this.miningTick = 0;
    }

    @Override
    public void tick() {
        LivingEntity target = this.entity.getTarget();
        if (target == null) return;
        ServerLevel level = (ServerLevel) this.entity.level();

        // 0. Melee Range & LOS check to prevent mining/building when already in combat
        double distToTargetSqr = this.entity.distanceToSqr(target);
        boolean hasLOS = this.entity.getSensing().hasLineOfSight(target);
        boolean withinMeleeRange = distToTargetSqr < 14.0 && hasLOS;

        // 1. Check movement state
        boolean isPhysicallyMoving = this.entity.getDeltaMovement().horizontalDistanceSqr() > 0.001;
        if (!isPhysicallyMoving && !withinMeleeRange) {
            this.stuckTicks++;
        } else {
            this.stuckTicks = 0;
        }

        // 2. Assistance check
        Mob ally = this.findStuckAlly(level, entity);
        boolean needsConstruction = (ally != null) || (!withinMeleeRange && (this.stuckTicks > 20 || !this.entity.getNavigation().isDone()));

        if (!needsConstruction) {
            this.entity.getNavigation().moveTo(target, 1.0);
            this.resetMining(level, entity);
            return;
        }

        LivingEntity activeTarget = (ally != null && ally.getTarget() != null) ? ally.getTarget() : target;
        Vec3 startPoint = (ally != null) ? ally.position() : this.entity.position();

        Vec3 toTarget = activeTarget.position().subtract(startPoint);
        double horizontalDistSqr = toTarget.horizontalDistanceSqr();
        Direction dir = Direction.getNearest(toTarget.x, 0, toTarget.z);
        double dy = activeTarget.getY() - startPoint.y;

        BlockPos anchorPos = this.findBestAnchor(level, entity, activeTarget);
        BlockPos nextStep;
        
        // Corrected Y-offset logic: anchorPos is the solid support, nextStep is the air space for feet.
        if (dy > 0.8 && horizontalDistSqr < 25.0) {
            nextStep = anchorPos.relative(dir).above(2); // Step up (staircase)
        } else if (dy < -1.5 && horizontalDistSqr < 25.0) {
            nextStep = anchorPos.relative(dir); // Step down (dig down)
        } else {
            nextStep = anchorPos.relative(dir).above(); // Move horizontally
        }

        // --- Proactive Block Breaking ---
        if (this.tryClearPath(level, entity, nextStep)) {
            this.entity.getNavigation().stop();
            return;
        } else {
            this.resetMining(level, entity);
        }

        if (this.buildCooldown <= 0) {
            if (this.ensurePathExists(level, entity, nextStep, activeTarget)) {
                this.buildCooldown = 3;
            }
        } else {
            this.buildCooldown--;
        }

        this.executeMergedMovement(entity, activeTarget, nextStep);
    }

    private boolean tryClearPath(ServerLevel level, E entity, BlockPos nextStep) {
        int height = (int) Math.ceil(entity.getBbHeight());
        // 1. Clear current path
        for (int i = 0; i < height; i++) {
            BlockPos p = nextStep.above(i);
            if (isSolid(level, p) && !this.placedBlocks.contains(p)) {
                if (level.getBlockState(p).getDestroySpeed(level, p) >= 0) {
                    this.tickMining(level, entity, p);
                    return true;
                }
            }
        }
        // 2. Proactive tunneling if stuck
        if (this.stuckTicks > 10) {
            Direction dir = Direction.getNearest(nextStep.getX() - entity.getX(), 0, nextStep.getZ() - entity.getZ());
            BlockPos forward = nextStep.relative(dir);
            for (int i = 0; i < height; i++) {
                BlockPos p = forward.above(i);
                if (isSolid(level, p) && !this.placedBlocks.contains(p)) {
                    if (level.getBlockState(p).getDestroySpeed(level, p) >= 0) {
                        this.tickMining(level, entity, p);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean ensurePathExists(ServerLevel level, E entity, BlockPos targetFloor, LivingEntity target) {
        BlockPos actualFloor = targetFloor.below();
        if (level.getBlockState(actualFloor).isAir()) {
            if (this.canReach(entity, actualFloor) && !this.isProtected(actualFloor)) {
                if (canPlaceAt(level, actualFloor)) {
                    this.placeBlock(level, entity, actualFloor);
                    return true;
                }
            }
        }
        
        double dy = target.getY() - this.entity.getY();
        if (dy > 1.2 && (isSolid(level, actualFloor) || this.placedBlocks.contains(actualFloor))) {
            if (level.getBlockState(targetFloor).isAir() && !this.isProtected(targetFloor)) {
                if (this.canReach(entity, targetFloor)) {
                    this.placeBlock(level, entity, targetFloor);
                    return true;
                }
            }
        }
        return false;
    }

    private void executeMergedMovement(E entity, LivingEntity target, BlockPos nextStep) {
        this.entity.getLookControl().setLookAt(target.getX(), target.getY(), target.getZ());
        Vec3 moveVec = Vec3.atBottomCenterOf(nextStep);
        
        if (isSolid((ServerLevel)this.entity.level(), nextStep.below()) || this.placedBlocks.contains(nextStep.below())) {
            this.entity.getMoveControl().setWantedPosition(moveVec.x, moveVec.y, moveVec.z, 1.3);
            if (nextStep.getY() > this.entity.getY() + 0.2) {
                this.entity.getJumpControl().jump();
            }
        } else {
            if (this.entity.position().distanceToSqr(moveVec) < 4.0) {
                this.entity.getNavigation().stop();
            } else {
                this.entity.getNavigation().moveTo(target, 1.0);
            }
        }
    }

    private BlockPos findBestAnchor(ServerLevel level, E entity, LivingEntity target) {
        BlockPos selfPos = this.entity.blockPosition();
        if (!this.entity.onGround() && this.entity.getDeltaMovement().y > 0) selfPos = selfPos.below();
        
        BlockPos best = selfPos;
        double bestDistSqr = target.distanceToSqr(Vec3.atCenterOf(best));

        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos p = selfPos.offset(x, y, z);
                    if (isSolid(level, p) || this.placedBlocks.contains(p)) {
                        double d = target.distanceToSqr(Vec3.atCenterOf(p));
                        if (d < bestDistSqr) {
                            best = p;
                            bestDistSqr = d;
                        }
                    }
                }
            }
        }
        return best;
    }

    private boolean isProtected(BlockPos pos) {
        return this.protectedAir.contains(pos);
    }

    private boolean canReach(E entity, BlockPos pos) {
        return this.entity.position().add(0, 1, 0).distanceToSqr(Vec3.atCenterOf(pos)) <= 6.25; 
    }

    private void placeBlock(ServerLevel level, E entity, BlockPos pos) {
        BlockState state = getBlockForMob(entity);
        level.setBlockAndUpdate(pos, state);
        level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0f, 0.8f);
        org.plugin.hardmore.utility.TemporaryBlockManager.register(level, pos, 400);
        
        this.placedBlocks.add(pos);
        this.protectedAir.add(pos.above(1));
        this.protectedAir.add(pos.above(2));

        if (this.placedBlocks.size() > 50) {
            this.placedBlocks.remove(0);
            this.protectedAir.remove(0);
            this.protectedAir.remove(0);
        }
    }

    private BlockState getBlockForMob(E entity) {
        if (entity instanceof net.minecraft.world.entity.monster.Zombie) return Blocks.DIRT.defaultBlockState();
        if (entity instanceof net.minecraft.world.entity.monster.AbstractSkeleton) return Blocks.COBBLESTONE.defaultBlockState();
        if (entity instanceof net.minecraft.world.entity.monster.Spider) return Blocks.MOSS_BLOCK.defaultBlockState();
        if (entity instanceof net.minecraft.world.entity.monster.EnderMan) return Blocks.END_STONE.defaultBlockState();
        if (entity instanceof net.minecraft.world.entity.monster.Creeper) return Blocks.DIRT.defaultBlockState();
        if (entity instanceof net.minecraft.world.entity.monster.piglin.PiglinBrute) return Blocks.NETHERRACK.defaultBlockState();
        if (this.entity.getTags().contains("hardmore_boss_level_")) return Blocks.OBSIDIAN.defaultBlockState();
        return Blocks.DIRT.defaultBlockState();
    }

    private void tickMining(ServerLevel level, E entity, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0) { this.resetMining(level, entity); return; }

        if (!pos.equals(this.miningPos)) {
            this.resetMining(level, entity);
            this.miningPos = pos;
            float toolSpeed = 6.0f; // Slightly faster mining for enhanced mobs
            boolean isCorrectTool = state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE) || state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL);
            float damagePerTick = isCorrectTool ? (toolSpeed / (hardness * 25.0f)) : (1.5f / (hardness * 80.0f));
            this.maxMiningTicks = (int) Math.ceil(1.0f / damagePerTick);
            if (this.maxMiningTicks <= 0) this.maxMiningTicks = 1;
        }

        this.entity.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        this.entity.swing(InteractionHand.MAIN_HAND);
        this.miningTick++;
        int nextProgress = (int) ((float) this.miningTick / (float) this.maxMiningTicks * 10.0f);
        if (nextProgress != this.miningProgress) {
            this.miningProgress = nextProgress;
            level.destroyBlockProgress(this.entity.getId(), pos, this.miningProgress);
        }
        if (this.miningTick >= this.maxMiningTicks) {
            level.destroyBlock(pos, false);
            this.resetMining(level, entity);
        }
    }

    private Mob findStuckAlly(ServerLevel level, E entity) {
        List<Mob> allies = level.getEntitiesOfClass(Mob.class, this.entity.getBoundingBox().inflate(8.0), 
            e -> e != entity && e.isAlive() && e.getTarget() != null);
        for (Mob ally : allies) {
            if (ally.getDeltaMovement().horizontalDistanceSqr() < 0.001) return ally;
        }
        return null;
    }

    private boolean isSolid(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0 && state.isCollisionShapeFullBlock(level, pos);
    }

    private boolean canPlaceAt(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return (state.isAir() || state.canBeReplaced());
    }
}
