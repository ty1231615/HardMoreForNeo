package org.plugin.hardmore;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, Hardmore.MODID);

    public static final DeferredHolder<Attribute, Attribute> EVASION_RATE = ATTRIBUTES.register("evasion_rate",
            () -> new RangedAttribute("attribute.name.hardmore.evasion_rate", 0.0, 0.0, 50.0).setSyncable(true));

    // 状態異常蓄積 (0-100) - 基本的には隠しパラメータ的に使うが、属性として定義
    public static final DeferredHolder<Attribute, Attribute> STATUS_ACCUMULATION = ATTRIBUTES.register("status_accumulation",
            () -> new RangedAttribute("attribute.name.hardmore.status_accumulation", 0.0, 0.0, 100.0).setSyncable(true));

    // 裂傷耐性
    public static final DeferredHolder<Attribute, Attribute> LACERATION_RESISTANCE = ATTRIBUTES.register("laceration_resistance",
            () -> new RangedAttribute("attribute.name.hardmore.laceration_resistance", 0.0, 0.0, 100.0).setSyncable(true));

    // 弱体耐性
    public static final DeferredHolder<Attribute, Attribute> WEAKNESS_RESISTANCE = ATTRIBUTES.register("weakness_resistance",
            () -> new RangedAttribute("attribute.name.hardmore.weakness_resistance", 0.0, 0.0, 100.0).setSyncable(true));

    // 最大靭性 (閾値)
    public static final DeferredHolder<Attribute, Attribute> MAX_TOUGHNESS = ATTRIBUTES.register("max_toughness",
            () -> new RangedAttribute("attribute.name.hardmore.max_toughness", 100.0, 0.0, 100000.0).setSyncable(true));

    // 撃破特攻 (撃破時の追加ダメージ倍率) - 初期値 1.0 (100%)
    public static final DeferredHolder<Attribute, Attribute> DEFEAT_BONUS = ATTRIBUTES.register("defeat_bonus",
            () -> new RangedAttribute("attribute.name.hardmore.defeat_bonus", 1.0, 0.0, 100.0).setSyncable(true));

    // 削靭ボーナス
    public static final DeferredHolder<Attribute, Attribute> TOUGHNESS_REDUCTION_BONUS = ATTRIBUTES.register("toughness_reduction_bonus",
            () -> new RangedAttribute("attribute.name.hardmore.toughness_reduction_bonus", 0.0, 0.0, 1.0).setSyncable(true));

    // 切れ味 (研磨によるボーナス)
    public static final DeferredHolder<Attribute, Attribute> SHARPNESS = ATTRIBUTES.register("sharpness",
            () -> new RangedAttribute("attribute.name.hardmore.sharpness", 0.0, 0.0, 10.0).setSyncable(true));

    public static void register(IEventBus eventBus) {
        ATTRIBUTES.register(eventBus);
    }
}
