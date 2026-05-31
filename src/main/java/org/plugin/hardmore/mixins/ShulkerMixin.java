package org.plugin.hardmore.mixins;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import org.plugin.hardmore.utility.ShulkerDataSync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Shulker.class)
public abstract class ShulkerMixin extends Mob {
    protected ShulkerMixin(EntityType<? extends Mob> p_21368_, Level p_21369_) {
        super(p_21368_, p_21369_);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    protected void hardmore$defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(ShulkerDataSync.DATA_PSEUDO_RIDING_ID, false);
        builder.define(ShulkerDataSync.DATA_PSEUDO_RIDING_OWNER_ID, java.util.Optional.empty());
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void hardmore$shulkerPassengerTick(CallbackInfo ci) {
        if (this.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID)) {
            this.noPhysics = true;
            
            // クライアント側での座標追従
            if (this.level().isClientSide) {
                this.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_OWNER_ID).ifPresent(ownerId -> {
                    Player p = this.level().getPlayerByUUID(ownerId);
                    if (p != null && p.isAlive()) {
                        double offsetHeight = p.getBbHeight() + 0.7;
                        
                        // プレイヤーの現在と過去の座標から補間された「滑らかな位置」を計算し、自身の座標としてセット
                        // Minecraftのレンダラーは (xo + (x - xo) * partial) で描画するため、
                        // 自身の x と xo をプレイヤーに合わせれば滑らかになる
                        this.setPos(p.getX(), p.getY() + offsetHeight, p.getZ());
                        this.xo = p.xo;
                        this.yo = p.yo + offsetHeight;
                        this.zo = p.zo;
                        this.xOld = p.xOld;
                        this.yOld = p.yOld + offsetHeight;
                        this.zOld = p.zOld;


                        ShulkerAccessor accessor = (ShulkerAccessor) this;
                        accessor.setClientOldAttachPosition(null);
                        accessor.setClientSideTeleportInterpolation(0);
                    }
                });
            }
        } else if (this.noPhysics && !this.getTags().contains("hardmore_strengthened_no_physics")) {
            this.noPhysics = false;
        }
    }

    @Inject(method = "lerpTo(DDDFFI)V", at = @At("HEAD"), cancellable = true)
    private void hardmore$lerpTo(double x, double y, double z, float yRot, float xRot, int steps, CallbackInfo ci) {
        if (this.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID)) {
            ci.cancel();
        }
    }

    @Inject(method = "setPos(DDD)V", at = @At("HEAD"), cancellable = true)
    private void hardmore$setPos(double x, double y, double z, CallbackInfo ci) {
        if (this.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID) || this.getTags().contains("hardmore_shulker_friend")) {
            super.setPos(x, y, z);
            ci.cancel();
        }
    }

    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void hardmore$move(net.minecraft.world.entity.MoverType type, Vec3 pos, CallbackInfo ci) {
        if (this.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID)) {
            super.move(type, pos);
            ci.cancel();
        }
    }

    @Inject(method = "getRenderPosition", at = @At("HEAD"), cancellable = true)
    private void hardmore$getRenderPosition(float partial, CallbackInfoReturnable<java.util.Optional<Vec3>> cir) {
        if (this.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID) || this.getTags().contains("hardmore_shulker_friend")) {
            cir.setReturnValue(java.util.Optional.empty());
        }
    }

    @Inject(method = "makeBoundingBox", at = @At("HEAD"), cancellable = true)
    private void hardmore$makeBoundingBox(CallbackInfoReturnable<net.minecraft.world.phys.AABB> cir) {
        if (this.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID)) {
            // カリング(画面外判定)を防ぐため、実際の座標に基づいたAABBを返す
            // 当たり判定自体は canBeCollidedWith = false で無効化されているためジャンプの邪魔にはならない
            float w = this.getBbWidth() / 2.0F;
            cir.setReturnValue(new net.minecraft.world.phys.AABB(this.getX() - w, this.getY(), this.getZ() - w, this.getX() + w, this.getY() + this.getBbHeight(), this.getZ() + w));
        }
    }

    @Inject(method = "canStayAt", at = @At("HEAD"), cancellable = true)
    private void hardmore$canStayAt(net.minecraft.core.BlockPos pos, net.minecraft.core.Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (this.getEntityData().get(ShulkerDataSync.DATA_PSEUDO_RIDING_ID)) {
            cir.setReturnValue(true);
        }
    }

    @Override
    public PlayerTeam getTeam() {
        return super.getTeam();
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity entity) {
        if (this.getPersistentData().contains("hardmore_shulker_owner")) {
            java.util.UUID ownerId = this.getPersistentData().getUUID("hardmore_shulker_owner");
            if (entity.getUUID().equals(ownerId)) return true;
        }
        return super.isAlliedTo(entity);
    }
}
