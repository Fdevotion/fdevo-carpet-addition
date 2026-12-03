package com.fdevo.carpetaddition;

import carpet.CarpetServer;
import com.fdevo.carpetaddition.helpers.ConfigPrune;
import com.fdevo.carpetaddition.helpers.rule.dyedTerracotta.DyedTerracottaHelper;
import com.fdevo.carpetaddition.helpers.rule.barrierRecipe.BarrierRecipe;
import com.fdevo.carpetaddition.helpers.rule.betterWrench.BetterWrenchHelper;
import com.fdevo.carpetaddition.helpers.rule.betterFluidPlacement.BetterFluidPlacementHelper;
import com.fdevo.carpetaddition.helpers.rule.chunkTicketView.ChunkTicketViewHelper;
import com.fdevo.carpetaddition.helpers.rule.chunkTicketView.ChunkTicketViewPayload;
import com.fdevo.carpetaddition.helpers.rule.dyedTerracotta.DyedTerracottaRecipes;
import com.fdevo.carpetaddition.helpers.rule.lightBlockRecipe.LightBlockRecipe;
import com.fdevo.carpetaddition.helpers.rule.endPortalFrameRecipe.EndPortalFrameRecipe;
import com.fdevo.carpetaddition.helpers.rule.endGateway.CustomEndGatewayHelper;
import com.fdevo.carpetaddition.helpers.rule.endGateway.EndGatewayHelper;
import com.fdevo.carpetaddition.helpers.rule.exitPortal.ExitPortalHelper;import com.fdevo.carpetaddition.helpers.rule.infiniteBeacon.InfiniteBeaconHelper;
import com.fdevo.carpetaddition.helpers.rule.manualOxidation.ManualOxidationHelper;
import com.fdevo.carpetaddition.helpers.rule.infiniteWaterBottle.InfiniteWaterBottleHelper;
import com.fdevo.carpetaddition.helpers.rule.mineableEndPortalFrame.MineableEndPortalFrameHelper;
import com.fdevo.carpetaddition.helpers.rule.observerZone.ObserverZoneHelper;
import com.fdevo.carpetaddition.helpers.rule.observerZone.ObserverZonePayload;
import com.fdevo.carpetaddition.helpers.rule.replaceFiller.ReplaceFillerPayload;
import com.fdevo.carpetaddition.helpers.rule.safeElytra.SafeElytraHelper;
import com.fdevo.carpetaddition.helpers.rule.sweeper.SweeperHelper;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mod 入口：唯一职责就是把 {@link FdevoCarpetExtension} 注册给 Carpet。
 *
 * <p>Carpet 26.3 没有 {@code carpet:extension} 这类入口点，也没有 by-classpath 扫描；
 * 官方做法就是在 ModInitializer 里调用 {@code CarpetServer.manageExtension(...)}。
 * 注意必须从普通 ModInitializer 调用——从 mixin 里调用会被 Carpet 检测到并打警告。</p>
 */
public class FdevoCarpetAddition implements ModInitializer {

    public static final String MOD_ID = "fdevo-carpet-addition";
    public static final String MOD_NAME = "Fdevo Carpet Addition";

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** 构建时由 processResources 展开，这里兜底只用于 IDE 直接跑的极端情况。 */
    public static String version() {
        return FabricLoader.getInstance()
                .getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("dev");
    }

    @Override
    public void onInitialize() {
        CarpetServer.manageExtension(new FdevoCarpetExtension());
        // 规则触发的行为钩子：伤害拦截走 Fabric 的 ALLOW_DAMAGE，不需要 mixin。
        SafeElytraHelper.register();
        // 末地门框架的「挖掉掉本体」；能不能挖由 BlockStateBaseMixin 负责。
        MineableEndPortalFrameHelper.register();
        // 水瓶 + 潜行 + 右键推进铜的氧化阶段，只挂 Fabric 的右键事件。
        ManualOxidationHelper.register();
        // 无限水瓶：副手水桶 + 主手水瓶时，把「使用水瓶」的消耗整个接管掉。
        InfiniteWaterBottleHelper.register();
        // 更好的扳手：副手镐子 + 主手空手右键，复用 Carpet 的方块旋转逻辑。
        BetterWrenchHelper.register();
        // 染料右键陶瓦就地染色；配方那一半由 DyedTerracottaRecipes 按规则开关动态挂载数据包。
        DyedTerracottaHelper.register();
        // 无限增益：每个 tick 补齐信标那 6 种效果（duration = -1）。
        InfiniteBeaconHelper.register();
        // 局部禁用侦测器：左键/右键两点选区，区域内侦测器由 ObserverBlockMixin 拦掉。
        ObserverZoneHelper.register();
        // 选区两个角同步给客户端（生存助手拿它画框），并注册 S2C 载荷类型。
        ObserverZonePayload.register();
        // 区块加载范围：服务端收集加载票覆盖的区块并推给客户端，客户端画橙色格子。
        ChunkTicketViewHelper.register();
        ChunkTicketViewPayload.register();
        // 「替换投影容器填充物」：服务端只推规则开关，真正的替换在客户端（生存助手）做。
        ReplaceFillerPayload.register();
        // 龙蛋折跃门：改名后的龙蛋 + 打火石右键，直接变折跃门并互向配对（颜色由名字算）。
        // 必须排在 ExitPortalHelper / EndGatewayHelper 前面：这三条规则用的是同一个「打火石点龙蛋」动作，
        // 而折跃门的摆法里龙蛋正下方本来就是基岩，返回门那条的判据同样成立 —— 先注册的才能抢到这次点击。
        // 它接管后再交给下面两条：转换完方块已经不是龙蛋，它们会自己 PASS。
        CustomEndGatewayHelper.register();
        // 可生成的返回传送门：打火石右键「基岩上的龙蛋」，就地铺一座和主岛一样的返回传送门。
        ExitPortalHelper.register();
        // 可生成的末地折跃门：12 格基岩摆成原版形 + 中间龙蛋，打火石右键龙蛋生成折跃门。
        EndGatewayHelper.register();
        // 更好的放置流体：副手冰/岩浆块 + 主手水桶/岩浆桶时，桶不消耗、消耗副手那块。
        BetterFluidPlacementHelper.register();
        // 扫地机：规则打开后按间隔清理掉落物，名单从 config/fdevo_aux/sweeper_filter.json 热加载。
        SweeperHelper.register();
        // 资源重载与给玩家上效果都得等服务器完全就绪，不能在 onInitialize 里做。
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            // 必须抢在 Carpet 读 fca.conf 之前：带 BOM 的话第一行规则会被静默忽略。
            ConfigPrune.stripBom(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            DyedTerracottaRecipes.sync(server);
            EndPortalFrameRecipe.sync(server);
            BarrierRecipe.sync(server);
            LightBlockRecipe.sync(server);
            if (FdevoSettings.infiniteBeacon) {
                InfiniteBeaconHelper.applyAll(server);
            }
        });
        LOGGER.info("[{}] v{} 已向 Carpet 注册扩展", MOD_NAME, version());
    }
}
