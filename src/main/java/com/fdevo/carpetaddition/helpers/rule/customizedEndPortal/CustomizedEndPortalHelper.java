package com.fdevo.carpetaddition.helpers.rule.customizedEndPortal;

import com.fdevo.carpetaddition.FdevoSettings;

/**
 * 「客制化末地门」规则的行为出口：让末地传送门方块（{@code end_portal}）可挖掘，硬度按黑曜石。
 *
 * <p>对应 Carpet AMS Addition 的 {@code customizedNetherPortal}。AMS 那边除了改硬度，
 * 还要 mixin {@code NetherPortalBlock#updateShape} 阻止地狱门方块在框架被拆时自毁；
 * 末地门方块没有这套逻辑（{@code EndPortalBlock} 不重写 {@code updateShape}），
 * 所以这里只改硬度，挖掉一块就只是缺一块。</p>
 */
public final class CustomizedEndPortalHelper {

    /** 黑曜石的硬度，即 {@code Blocks.OBSIDIAN} 的 destroyTime。 */
    public static final float OBSIDIAN_HARDNESS = 50.0F;

    private CustomizedEndPortalHelper() {
    }

    public static boolean enabled() {
        return FdevoSettings.customizedEndPortal;
    }
}
