package com.fdevo.carpetaddition.helpers.rule.endGateway;

import com.fdevo.carpetaddition.FdevoSettings;

/**
 * 「末地折跃门方块可挖掘」的行为出口。
 *
 * <p>这条能力已经并进 {@code customEndGateway}（0.42.0 起不再单独提供规则），
 * 所以 {@link #enabled()} 直接看 {@code customEndGateway}：只要开着龙蛋折跃门，
 * 折跃门方块就能被镐挖掉。</p>
 *
 * <p>原版 {@code end_gateway} 的硬度是 -1（{@code Blocks#END_GATEWAY} 用
 * {@code Properties.of().noCollission().randomTicks().strength(-1.0F, 3_600_000.0F) ...}），
 * 硬度为 -1 时 {@code BlockStateBase#getDestroyProgress} 直接返回 0，进度条一点都不涨，
 * 所以只能在 {@code getDestroySpeed} 这层把硬度换掉。见
 * {@code com.fdevo.carpetaddition.mixin.BlockStateBaseMixin}。</p>
 *
 * <p>「必须用镐子」由同一个 mixin 在 {@code getDestroyProgress} 里挡：手里不是镐子就直接返回 0。
 * 「不掉落方块」是原版行为——{@code end_gateway} 没有掉落表，挖掉就是消失，
 * 这里不需要额外拦，反而要避免像「末地传送门框架」那样补掉落。</p>
 */
public final class MineableEndGatewayHelper {

    /** 黑曜石的硬度，即 {@code Blocks.OBSIDIAN} 的 destroyTime。 */
    public static final float OBSIDIAN_HARDNESS = 50.0F;

    private MineableEndGatewayHelper() {
    }

    public static boolean enabled() {
        // 已并入 customEndGateway：开龙蛋折跃门就同时获得「折跃门可挖」。
        return FdevoSettings.customEndGateway;
    }
}
