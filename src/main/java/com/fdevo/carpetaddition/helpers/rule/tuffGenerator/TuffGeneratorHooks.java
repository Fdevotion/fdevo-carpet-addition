package com.fdevo.carpetaddition.helpers.rule.tuffGenerator;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 凝灰岩刷石机：深暗之域里岩浆遇水生成凝灰岩，而不是石头 / 圆石。
 *
 * <p>原版把「岩浆 + 水」变成固体的地方有两处：</p>
 * <ul>
 *   <li>{@code LavaFluid#spreadTo}：岩浆往下流进水里时，把水方块换成石头；</li>
 *   <li>{@code LiquidBlock#shouldSpreadLiquid}：岩浆方块旁边有水时，把岩浆换成黑曜石（源头）或圆石（流动）。</li>
 * </ul>
 *
 * <p>本规则只改后两种固体产物（石头、圆石）：在深暗之域里它们变成凝灰岩；黑曜石不变，
 * 因为在源头岩浆旁边放水得到黑曜石是玩家常用的玩法。</p>
 */
public final class TuffGeneratorHooks {

    private TuffGeneratorHooks() {
    }

    /**
     * 这个位置要不要生成凝灰岩：规则开着、而且这一格属于深暗之域。
     */
    public static boolean shouldReplace(Level level, BlockPos pos) {
        if (!FdevoSettings.tuffGenerator) {
            return false;
        }
        return level.getBiome(pos).is(Biomes.DEEP_DARK);
    }

    /**
     * 把这一格换成凝灰岩，并播放「岩浆遇水」的滋滋声（{@code 1501} 就是原版 {@code fizz} 用的事件号）。
     */
    public static void placeTuff(Level level, BlockPos pos, BlockState replaced) {
        level.setBlock(pos, Blocks.TUFF.defaultBlockState(), 3, 512);
        level.levelEvent(1501, pos, 0);
    }
}
