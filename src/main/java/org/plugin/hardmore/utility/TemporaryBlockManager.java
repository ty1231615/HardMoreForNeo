package org.plugin.hardmore.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.plugin.hardmore.Hardmore;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * モブが配置した一時的なブロックを管理するクラス。
 * 一定時間後にひび割れ演出を伴って消滅させる。
 */
@EventBusSubscriber(modid = Hardmore.MODID)
public class TemporaryBlockManager {

    private static class TempBlock {
        final BlockPos pos;
        final ServerLevel level;
        int age;
        final int maxAge;
        final int id; // ひび割れ演出用のユニークID

        TempBlock(BlockPos pos, ServerLevel level, int maxAge) {
            this.pos = pos;
            this.level = level;
            this.age = 0;
            this.maxAge = maxAge;
            this.id = pos.hashCode(); // 座標ベースの簡易ID
        }
    }

    private static final List<TempBlock> ACTIVE_BLOCKS = new ArrayList<>();

    /**
     * 一時的なブロックを登録する
     */
    public static void register(ServerLevel level, BlockPos pos, int durationTicks) {
        // 同じ場所に重複登録されないようにチェック
        ACTIVE_BLOCKS.removeIf(b -> b.pos.equals(pos) && b.level == level);
        ACTIVE_BLOCKS.add(new TempBlock(pos.immutable(), level, durationTicks));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<TempBlock> it = ACTIVE_BLOCKS.iterator();
        while (it.hasNext()) {
            TempBlock b = it.next();
            b.age++;

            // ひび割れ演出 (残り時間の30%から開始)
            int startCracking = (int) (b.maxAge * 0.7);
            if (b.age > startCracking) {
                float progress = (float) (b.age - startCracking) / (float) (b.maxAge - startCracking);
                int stage = (int) (progress * 10); // 0-9
                b.level.destroyBlockProgress(b.id, b.pos, stage);
            }

            // 消滅
            if (b.age >= b.maxAge) {
                b.level.destroyBlockProgress(b.id, b.pos, -1); // 演出リセット
                // まだ空気になっていなければ（あるいは別のブロックに変わっていなければ）消去
                BlockState current = b.level.getBlockState(b.pos);
                // 他のモブが上書きした可能性もあるため、バニラの空気以外なら消す
                if (!current.isAir()) {
                    b.level.destroyBlock(b.pos, false);
                }
                it.remove();
            }
        }
    }
}
