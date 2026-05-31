package org.plugin.hardmore;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import org.plugin.hardmore.entities.ModEntities;

/**
 * エンティティの属性（体力、移動速度、追跡範囲など）を変更・登録するクラス。
 * 全てのモンスターに対する一括強化や、特定のボス、カスタムエンティティのステータス設定を行います。
 */
@EventBusSubscriber(modid = Hardmore.MODID, bus = EventBusSubscriber.Bus.MOD)
public class AttributesModifier {

    /**
     * 既存のエンティティ属性を修正します。
     * モンスター全体のステップ高度、ノックバック耐性、追跡範囲を底上げします。
     */
    @SubscribeEvent
    public static void RefineAttributes(EntityAttributeModificationEvent event) {
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            // 全ての LivingEntity に属性を追加
            // 注意: DeferredHolder は直接渡すことで、イベント内で安全に処理されます。
            // .get() を呼んでしまうとレジストリバインド前にアクセスすることになり、NullPointerException が発生します。
            event.add(type, ModAttributes.EVASION_RATE);
            event.add(type, ModAttributes.STATUS_ACCUMULATION);
            event.add(type, ModAttributes.LACERATION_RESISTANCE);
            event.add(type, ModAttributes.WEAKNESS_RESISTANCE);
            event.add(type, ModAttributes.MAX_TOUGHNESS);
            event.add(type, ModAttributes.DEFEAT_BONUS);
            event.add(type, ModAttributes.TOUGHNESS_REDUCTION_BONUS);
            event.add(type, ModAttributes.SHARPNESS);
            
            if (!event.has(type, Attributes.SCALE)) {
                event.add(type, Attributes.SCALE, 1.0);
            }

            if (!event.has(type, Attributes.ATTACK_DAMAGE)) {
                event.add(type, Attributes.ATTACK_DAMAGE, 2.0);
            }

            if (type.getCategory() == MobCategory.MONSTER) {
                if (!event.has(type, Attributes.STEP_HEIGHT)) {
                    event.add(type, Attributes.STEP_HEIGHT, 1.0);
                }
                if (!event.has(type, Attributes.KNOCKBACK_RESISTANCE)) {
                    event.add(type, Attributes.KNOCKBACK_RESISTANCE, 0.3);
                }
                // モンスターの索敵・追跡範囲を大幅に強化
                event.add(type, Attributes.FOLLOW_RANGE, Config.defaultDetectionRange);
            }
        }
        
        if (!event.has(EntityType.WITHER, Attributes.STEP_HEIGHT)) {
            event.add(EntityType.WITHER, Attributes.STEP_HEIGHT, 4);
        }
    }

    /**
     * 新しく追加されたカスタムエンティティのデフォルト属性を登録します。
     */
    @SubscribeEvent
    public static void AttachAttribute(EntityAttributeCreationEvent event) {
        event.put(
                ModEntities.Bob.get(),
                LivingEntity.createLivingAttributes()
                        .add(Attributes.MAX_HEALTH, 50)
                        .add(Attributes.FOLLOW_RANGE, 100.0)
                        .add(Attributes.ATTACK_SPEED, 1.0)
                        .add(Attributes.ATTACK_DAMAGE, 1.0)
                        .build()
        );
        event.put(
                ModEntities.ASTRAL_WITHER.get(),
                LivingEntity.createLivingAttributes()
                        .add(Attributes.FLYING_SPEED)
                        .add(Attributes.MAX_HEALTH, 6000.0)
                        .add(Attributes.FOLLOW_RANGE,100.0)
                        .add(Attributes.ATTACK_DAMAGE,3.0)
                        .add(Attributes.ATTACK_SPEED, 1.0)
                        .build()
        );
    }

}
