package com.fdevo.carpetaddition.helpers.rule.sweeper;

import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

/**
 * 扫地机规则的接线层：规则本身不清理任何东西，全部交给 {@link SweeperPack} 挂载的数据包。
 *
 * <p>历史：0.35.0 之前这里是纯 Java 实现（自己扫实体、自己读白名单文件、自己倒计时）。
 * 现在改成「规则开关 = 世界数据包 {@code sweeper_dp} 的挂载开关」，好处是清理逻辑、血条、
 * 提示音、抬头下蹲开菜单、每个玩家的静音标签都只有数据包一份实现，改行为直接改 {@code .mcfunction}。</p>
 */
public final class SweeperHelper {

    private SweeperHelper() {
    }

    public static void register() {
        // 服务器起来（含 /reload）时对一次账：规则开着但包不在就补装，规则关着但包还在就拆掉。
        ServerLifecycleEvents.SERVER_STARTED.register(SweeperPack::sync);
    }

    /** 规则被改动时调用；{@code changed} 是这次变的那条规则名。 */
    public static void onRuleChanged(MinecraftServer server, String changed) {
        if (server == null) {
            return;
        }
        // 玩家主动把规则打开 → 立刻开工；规则关掉 → 拆包并清干净。
        // 进世界那条路径走的是 SweeperPack.sync（待机）。
        if (FdevoSettings.fdevoSweeper) {
            SweeperPack.syncAndStart(server);
        } else {
            SweeperPack.sync(server);
        }
    }

    /** {@code /fca sweeper now}：调数据包的 {@code sweeper:sweep}。 */
    public static boolean sweepNow(MinecraftServer server) {
        return SweeperPack.sweepNow(server);
    }

    public static boolean isInstalled(MinecraftServer server) {
        return SweeperPack.isInstalled(server);
    }
}
