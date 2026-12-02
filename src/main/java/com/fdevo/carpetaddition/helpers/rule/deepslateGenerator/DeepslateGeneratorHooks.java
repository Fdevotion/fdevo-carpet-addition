package com.fdevo.carpetaddition.helpers.rule.deepslateGenerator;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/**
 * 深板岩刷石机：地表以下（{@code y = -10 .. -64}）岩浆遇水生成深板岩圆石，而不是石头 / 圆石。
 *
 * <p>和凝灰岩刷石机相反——这个规则**排除**洞穴群系：深暗之域交给凝灰岩规则，繁茂洞穴和滴水石洞穴
 * 保持原版（那里本来就有自己的方块观感，硬塞深板岩会显得很怪）。</p>
 *
 * <p>原版把「岩浆 + 水」变成固体的地方还是那两处：{@code LavaFluid#spreadTo}（往下流进水 → 石头）
 * 与 {@code LiquidBlock#shouldSpreadLiquid}（旁边有水 → 黑曜石 / 圆石）。这里只替换石头与圆石，
 * 黑曜石保持原样。</p>
 */
public final class DeepslateGeneratorHooks {

    /** 最深可用到世界底部；再低就不在这个规则的区间里。 */
    public static final int MIN_Y = -64;

    /** 上限是 -10（含），比这更高就还是原版石头 / 圆石。 */
    public static final int MAX_Y = -10;

    private DeepslateGeneratorHooks() {
    }

    /**
     * 这个位置要不要生成深板岩圆石：规则开着、高度落在 {@code -64 .. -10}、且不属于被排除的洞穴群系。
     */
    public static boolean shouldReplace(Level level, BlockPos pos) {
        if (!FdevoSettings.deepslateGenerator) {
            return false;
        }
        int y = pos.getY();
        if (y < MIN_Y || y > MAX_Y) {
            return false;
        }
        return !isExcludedBiome(level.getBiome(pos));
    }

    /**
     * 深暗之域（凝灰岩规则的地盘）、繁茂洞穴、滴水石洞穴都排除。
     */
    private static boolean isExcludedBiome(Holder<Biome> biome) {
        return biome.is(Biomes.DEEP_DARK)
                || biome.is(Biomes.LUSH_CAVES)
                || biome.is(Biomes.DRIPSTONE_CAVES);
    }

    /**
     * 把这一格换成深板岩圆石，并播放「岩浆遇水」的滋滋声（{@code 1501} 是原版 {@code fizz} 的事件号）。
     */
    public static void placeCobbledDeepslate(Level level, BlockPos pos) {
        level.setBlock(pos, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 3, 512);
        level.levelEvent(1501, pos, 0);
    }
}
