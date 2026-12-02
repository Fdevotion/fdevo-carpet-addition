package com.fdevo.carpetaddition.helpers.rule.replaceFiller;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.server.MinecraftServer;

/**
 * 「替换投影容器填充物」规则的开关桥：读值、推状态、打日志。
 *
 * <p>规则本体在 {@link FdevoSettings#replaceFiller}。替换动作在客户端做（投影数据只在客户端），
 * 所以这里只负责把开关状态送到客户端。</p>
 */
public final class ReplaceFillerSettings {

    private ReplaceFillerSettings() {
    }

    public static boolean enabled() {
        return FdevoSettings.replaceFiller;
    }

    /** 规则被 {@code /fca replaceFiller} 或 {@code /fca replaceFillerTypes} 改动时调用。 */
    public static void onRuleChanged(MinecraftServer server) {
        ReplaceFillerPayload.broadcast(server);
        FdevoCarpetAddition.LOGGER.info("[fca] replace filler {} (types: {})",
                enabled() ? "enabled" : "disabled",
                com.fdevo.carpetaddition.FdevoSettings.replaceFillerTypes);
    }
}
