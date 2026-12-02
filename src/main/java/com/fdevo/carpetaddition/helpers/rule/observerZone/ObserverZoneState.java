package com.fdevo.carpetaddition.helpers.rule.observerZone;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;

/**
 * 侦测器 mixin 的判定入口。
 *
 * <p><b>性能要求</b>：每个侦测器的 tick、邻居更新、每次红石信号查询都会走这里，所以顺序是
 * 先看规则开关（一次静态读），再看有没有区域（一次 volatile 读），最后才比坐标。
 * 区域是一个不可变记录，换区域就是换引用，不需要任何锁。</p>
 *
 * <p>只在服务端生效：客户端那边的侦测器状态完全由服务端同步下来，如果在客户端也拦，
 * 画面上的侦测器会和服务器里的实际状态打架。</p>
 */
public final class ObserverZoneState {

    private static volatile ObserverZoneRegion region;

    private ObserverZoneState() {
    }

    public static ObserverZoneRegion region() {
        return region;
    }

    public static void setRegion(ObserverZoneRegion newRegion) {
        region = newRegion;
    }

    public static void clear() {
        region = null;
    }

    /** 这个位置的侦测器此刻是否应该「变哑巴」。 */
    public static boolean disablesObserver(BlockGetter getter, BlockPos pos) {
        if (!FdevoSettings.observerZone) {
            return false;
        }
        ObserverZoneRegion current = region;
        if (current == null) {
            return false;
        }
        if (!(getter instanceof ServerLevel level)) {
            return false;
        }
        return current.contains(level.dimension(), pos);
    }
}
