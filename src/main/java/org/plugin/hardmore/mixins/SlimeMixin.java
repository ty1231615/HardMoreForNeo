package org.plugin.hardmore.mixins;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Slime.class)
public abstract class SlimeMixin extends Entity {

    public SlimeMixin(EntityType<?> p_19870_, Level p_19871_) {
        super(p_19870_, p_19871_);
    }

    /**
     * スライムが分裂する際、新しく生成される個体に情報を引き継ぐためのタグを付与します。
     * 内部で新しいスライムが作成される瞬間（EntityType.create）をフックします。
     */
    @Redirect(method = "remove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/Entity;"))
    private Entity hardmore$tagSplitSlime(EntityType<Slime> type, Level level) {
        if (type.equals(EntityType.SLIME)) {
            Entity offspring = type.create(level);
            if (offspring != null) {
                // 分裂個体であることを示すタグ
                offspring.addTag("hardmore_slime_offspring");

                // 親がボスだった場合、そのレベルを引き継ぐ
                for (String tag : this.getTags()) {
                    if (tag.startsWith("hardmore_boss_level_")) {
                        offspring.addTag("hardmore_parent_boss_level_" + tag.substring("hardmore_boss_level_".length()));
                        break;
                    }
                }
            }
            return offspring;
        }
        return type.create(level);
    }
}
