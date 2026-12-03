package com.fdevo.carpetaddition.helpers.rule.endGateway;

/**
 * 读写折跃门方块实体自己的冷却（{@code TheEndGatewayBlockEntity#teleportCooldown}）。
 *
 * <p>原版这段字段是私有的，规则「折跃门玩家传送冷却」打开后要把它的「方块冷却」清掉：
 * 冷却只记在玩家身上，别的实体（生物、掉落物、末影珍珠）一律随便穿。</p>
 */
public interface GatewayCooldownAccess {

    /** 当前剩余冷却（tick）。 */
    int fcaTeleportCooldown();

    /** 直接改冷却（0 = 不冷却）。 */
    void fcaSetTeleportCooldown(int value);
}
