# 与 Carpet 的关系与目录结构

## 与 Carpet 主管理器的关系（0.39.0 起）

`/carpet` 的 “Browse categories” 只统计 **Carpet 主管理器自己的规则**
（`SettingsManager#getCategories()` 内部就是 `getCarpetRules()`，不跨管理器合并），
所以只挂在自己管理器上的扩展（identifier = `fca`）本来永远不会出现在那份分类表里 ——
AMS / TIS / REMS 能出现，是因为它们把规则注册进了主管理器。

0.38.0 曾尝试「两边都登记」（同一批规则对象再 `addCarpetRule` 进主管理器），
结果所有枚举管理器的界面（例如 DDS 的规则管理器）把 28 条规则显示成 56 条：
来自 `fca` 的那份查 `fca.rule.*` 显示中文，来自主管理器的那份查 `carpet.rule.*` 落空、回落成英文原名。

**0.39.0 起彻底并进主管理器**：

- `FdevoCarpetExtension#onGameStarted()` 只做一件事：`CarpetServer.settingsManager.parseSettingsClass(FdevoSettings.class)`，
  规则从此是主管理器的规则（分类 `[FCA]` / `[feature]` / `[survival]`）；
- `extensionSettingsManager()` 返回 `null` —— Carpet 不再建 `fca` 管理器，也就没有 `fca.conf` 了；
- 配置读写全在 `<世界>/carpet.conf`，`/carpet setDefault <规则> <值>` 就是持久化；
- `/fca` 仍是本模组注册的**别名入口**（帮助、`/fca Feature` 分类浏览、`/fca <规则>`、
  `/fca <规则> <值>`、`/fca cl`、`/fca sweeper ...`），改的值和 `/carpet` 是同一份；
- 客户端命令是 `/fsa replace`（不是 `/fca replace`，原因见上文）；
- 规则观察者挂在主管理器上，所以 `/carpet <规则> <值>` 与 `/fca <规则> <值>` 一样会触发
  数据包装卸与载荷推送（`[fca] data pack ... enabled`、`[fca] chunk ticket view enabled` 这些日志）。



## 目录

- `src/main/java/com/fdevo/carpetaddition/FdevoCarpetAddition.java` — mod 入口，`CarpetServer.manageExtension(...)`
- `.../FdevoCarpetExtension.java` — Carpet 扩展：解析规则类、规则变更回调、配置迁移入口、翻译加载
- `.../FdevoSettings.java` — 只放规则字段（规则名、注解、默认值）
- `.../helpers/SettingsMigration.java` — 旧配置 `fdevocarpet.conf` → `fca.conf` 迁移
- `.../helpers/ConfigPrune.java` — 清理 `fca.conf` 里已删除规则的残留键
- `.../helpers/rule/safeElytra/SafeElytraHelper.java` — 撞墙伤害拦截（Fabric `ALLOW_DAMAGE`）
- `.../helpers/rule/endGateway/EndGatewayHelper.java` — 12 格基岩 + 龙蛋 → 折跃门（Fabric 右键事件）
- `.../helpers/rule/endGateway/MineableEndGatewayHelper.java` — 折跃门方块硬度开关（已并入 `customEndGateway`，配 `BlockStateBaseMixin`）
- `.../helpers/rule/mineableEndPortalFrame/MineableEndPortalFrameHelper.java` — 末地门框架硬度开关 + 破坏后掉本体（`PlayerBlockBreakEvents.AFTER`）
- `.../helpers/rule/customizedEndPortal/CustomizedEndPortalHelper.java` — 末地门方块硬度开关
- `.../helpers/rule/manualOxidation/ManualOxidationHelper.java` — 水瓶+潜行+右键推进铜的氧化阶段（Fabric `UseBlockCallback`）
- `.../helpers/rule/infiniteWaterBottle/InfiniteWaterBottleHelper.java` — 副手水桶做凭证时主手水瓶免消耗（Fabric `UseItemCallback`，`manualOxidation` 复用它的 `keepOnUse`）
- `.../helpers/rule/dyedTerracotta/DyedTerracottaHelper.java` — 染料右键普通陶瓦就地染色
- `.../helpers/recipepack/RecipePacks.java` — 世界级数据包的公共实现：写盘/删除/版本戳/`PackRepository` 重载，两条配方类规则共用
- `.../helpers/rule/dyedTerracotta/DyedTerracottaRecipes.java` — 按规则开关挂载/卸载 32 条陶瓦配方（16 条 1+1→1、16 条 8+1→8）
- `.../helpers/rule/endPortalFrameRecipe/EndPortalFrameRecipe.java` — 末地传送门框架的 1 条有序配方（按规则开关挂载）
- `.../helpers/rule/barrierRecipe/BarrierRecipe.java` — 屏障方块的 1 条有序配方（8 个红色染色玻璃 + 1 基岩，按规则开关挂载）
- `.../helpers/rule/lightBlockRecipe/LightBlockRecipe.java` — 光源方块的 1 条无序配方（六种发光方块各一个，按规则开关挂载）
- `.../helpers/rule/infiniteBeacon/InfiniteBeaconHelper.java` — 每 tick 补齐信标 6 效果（无限时长）
- `.../helpers/rule/observerZone/ObserverZoneHelper.java` — 选区工具左右键取两点、写存档、规则开关时唤醒区域里的侦测器
- `.../helpers/rule/observerZone/ObserverZoneRegion.java` — 区域 record（维度 + 两角），负责规范化与字符串编解码
- `.../helpers/rule/observerZone/ObserverZoneData.java` — 存 `world/data/fca_observer_zone.dat` 的 `SavedData`
- `.../helpers/rule/observerZone/ObserverZoneState.java` — 内存里的当前区域，供 mixin 快速判定
- `.../helpers/rule/observerZone/ObserverZonePayload.java` — 把区域推给客户端（生存助手据此画框）
- `.../helpers/rule/chunkTicketView/ChunkTicketViewHelper.java` — 每 10 tick 读加载票表、还原每张票的覆盖范围、按维度推给客户端（指纹没变不发包）
- `.../helpers/rule/chunkTicketView/ChunkTicketViewPayload.java` — 区块坐标列表的 S2C 载荷（维度 + 两个 varint 数组，上限 4096）
- `.../helpers/rule/fixedVault/FixedVaultLoot.java` — 解析 `fixedVaultLoot` 的字符串值（空 / `""` / 填错 id 都按原版随机，带缓存与告警）
- `.../helpers/rule/betterWrench/BetterWrenchHelper.java` — 副手镐子 + 主手空手右键转方块（先 Carpet 的 `BlockRotator#flipBlock`，再按 `facing` / `axis` / `rotation` 通用轮换）
- `.../helpers/rule/betterFluidPlacement/BetterFluidPlacementHelper.java` — 副手冰/岩浆块 + 主手水桶/岩浆桶：桶不消耗、扣副手那块（只调 `BucketItem#emptyContents`，主手不动）
- `.../mixin/NoAirborneMiningPenaltyMixin.java` — `getDestroySpeed` 返回时把空中惩罚的 ÷5 乘回来（避免和 dds 抢 `@ModifyConstant`）
- `.../mixin/NoSubmergedMiningPenaltyMixin.java` — 把 `getDestroySpeed` 里水下挖掘的乘数换成 1.0
- `.../helpers/rule/shulkerPickup/ShulkerPickupHelper.java` — 挖方块期间标记玩家，把掉落按「同物品盒 → 空盒 → 背包」塞进去
- `.../mixin/ServerPlayerGameModeMixin.java` — 在 `destroyBlock` 前后开/关「正在挖方块」的线程标记
- `.../mixin/DropsToInventoryMixin.java` — 拦 `ServerLevel#addFreshEntity`，把该窗口内生成的物品实体收进背包
- `.../helpers/rule/tuffGenerator/TuffGeneratorHooks.java` — 判定「深暗之域 + 规则开」，放凝灰岩并播岩浆遇水的滋滋声
- `.../mixin/LavaFluidTuffMixin.java` — 岩浆往下流进水里时生成凝灰岩（替代原版石头）
- `.../mixin/LiquidBlockTuffMixin.java` — 流动岩浆旁边有水时生成凝灰岩（替代原版圆石，源头黑曜石放行）
- `.../helpers/rule/deepslateGenerator/DeepslateGeneratorHooks.java` — 判定「y 在 -64..-10 且不在深暗之域/繁茂洞穴/滴水石洞穴」，放深板岩圆石
- `.../mixin/LavaFluidDeepslateMixin.java` — 岩浆往下流进水里时生成深板岩圆石（替代原版石头）
- `.../mixin/LiquidBlockDeepslateMixin.java` — 流动岩浆旁边有水时生成深板岩圆石（替代原版圆石，源头黑曜石放行）
- `.../helpers/rule/replaceFiller/ReplaceFillerPayload.java` — 把「替换投影容器填充物」的开关推给客户端（S2C）
- `.../helpers/rule/replaceFiller/ReplaceFillerSettings.java` — 规则值读取与开关变动时广播
- `.../client/ReplaceFillerClient.java` — 客户端入口：注册 `/fsa replace` 命令与开关载荷接收
- `.../client/SchematicFillers.java` — 遍历投影的容器 NBT，替换物品 id 并备份写回 `.litematic`
- `.../mixin/TicketStorageAccessor.java` — 读 `TicketStorage` 的整张票表（原版没有遍历入口）
- `.../mixin/ServerChunkCacheAccessor.java` — 取每个维度自己的 `TicketStorage`
- `.../mixin/BlockStateBaseMixin.java` — 两条末地门规则共用的硬度替换（`getDestroySpeed`）
- `.../mixin/ObserverBlockMixin.java` — 区域内的侦测器不 tick、不响应邻居、不输出信号
- `.../mixin/VaultBlockEntityMixin.java` — 固定宝库产出（替换奖励列表与预览物品）
- `.../mixin/TraderTradeMixin.java` — 游商交易不累加 uses（无限交易）
- `.../mixin/WanderingTraderDespawnMixin.java` — 命名后的游商不再倒计时消失
- `.../mixin/WanderingTraderSpawnerMixin.java` — 维度里已有活着的游商时不再刷新
- `.../helpers/rule/exitPortal/ExitPortalHelper.java` — 基岩 + 龙蛋 + 打火石右键，登记并生成返回传送门
- `.../mixin/EnderDragonFightAccessor.java` — 改 `exitPortalLocation`、调 `spawnExitPortal(boolean)`
- `src/main/resources/fdevo.mixins.json` — mixin 配置（`compatibilityLevel: JAVA_25`）
- `src/main/resources/fabric.mod.json` — mod 元数据（`depends` 里声明了 `carpet`，`custom.modmenu.parent` 指向 Carpet）
- `src/main/resources/assets/fdevo-carpet-addition/` — 图标与 `lang/{en_us,zh_cn}.json`
