package com.fdevo.carpetaddition.helpers.rule.endGateway;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 末地折跃门：玩家传送冷却。
 *
 * <p>原版的「折跃门冷却」是记在<b>方块</b>身上的（{@code TheEndGatewayBlockEntity#teleportCooldown}，
 * 每次有人穿门后 40 tick 内这扇门不再处理任何实体），所以换一扇门就能立刻再穿，
 * 而 Carpet Igny 的 {@code endGatewayPortalNoCooldown} 干脆把这段方块冷却去掉。</p>
 *
 * <p>本规则换成记在<b>玩家</b>身上的冷却：同一个人穿过任意一扇折跃门之后
 * {@value #COOLDOWN_TICKS} tick 内不会被任何折跃门传送。这样即使同时开着
 * {@code endGatewayPortalNoCooldown}（方块没冷却），人也得等一会儿才能再穿——
 * 两条规则互不冲突，一个是「门」，一个是「人」。</p>
 */
public final class GatewayPlayerCooldownHelper {

    /** 冷却时长（tick），和原版门方块的 40 tick 冷却对齐。 */
    public static final long COOLDOWN_TICKS = 40L;

    /** 玩家 UUID → 上一次被折跃门处理的游戏刻。 */
    private static final Map<UUID, Long> LAST_ENTRY = new ConcurrentHashMap<>();

    private GatewayPlayerCooldownHelper() {
    }

    public static boolean enabled() {
        return FdevoSettings.endGatewayPlayerCooldown;
    }

    /**
     * 这次进折跃门要不要被拦下来。
     *
     * <p>注意这里拦的是「再进一次」，不是「正在进行的传送」：原版的传送是
     * {@code setAsInsidePortal} 之后由玩家自己 tick 里的 {@code handlePortal} 完成的，
     * 我们取消 {@code entityInside} 只会让这一格不再刷新传送状态，已经挂上的传送照常做完。</p>
     */
    public static boolean isBlocked(ServerLevel level, ServerPlayer player) {
        if (!enabled()) {
            return false;
        }
        Long last = LAST_ENTRY.get(player.getUUID());
        if (last == null) {
            return false;
        }
        if (level.getGameTime() - last >= COOLDOWN_TICKS) {
            LAST_ENTRY.remove(player.getUUID());
            return false;
        }
        return true;
    }

    /** 记下这次穿门的时间。 */
    public static void markEntry(ServerLevel level, ServerPlayer player) {
        LAST_ENTRY.put(player.getUUID(), level.getGameTime());
    }

    /** 玩家下线时清掉记录，免得 UUID 攒着不放。 */
    public static void forget(ServerPlayer player) {
        LAST_ENTRY.remove(player.getUUID());
    }
}
