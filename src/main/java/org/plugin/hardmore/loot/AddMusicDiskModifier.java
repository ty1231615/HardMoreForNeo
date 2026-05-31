package org.plugin.hardmore.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 指定されたアイテムリストからランダムに1つ選んでルートに追加するモディファイア
 */
public class AddMusicDiskModifier extends LootModifier {
    public static final MapCodec<AddMusicDiskModifier> CODEC = RecordCodecBuilder.mapCodec(inst -> 
        codecStart(inst).and(
            BuiltInRegistries.ITEM.byNameCodec().listOf().fieldOf("items").forGetter(m -> m.items)
        ).apply(inst, AddMusicDiskModifier::new));

    private final List<Item> items;

    public AddMusicDiskModifier(LootItemCondition[] conditionsIn, List<Item> items) {
        super(conditionsIn);
        this.items = items;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!this.items.isEmpty()) {
            int index = context.getRandom().nextInt(this.items.size());
            generatedLoot.add(new ItemStack(this.items.get(index)));
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
