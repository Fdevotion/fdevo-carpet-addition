# fdevo-carpet-addition

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-3fb950?style=flat-square)](https://minecraft.net)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-dbd0a1?style=flat-square)](https://fabricmc.net)
[![Carpet](https://img.shields.io/badge/Requires-Carpet%2026.3-e0533c?style=flat-square)](https://modrinth.com/mod/carpet)
[![License](https://img.shields.io/badge/License-MIT-58a6ff?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/github/v/release/itooken/fdevo-carpet-addition?label=Release&style=flat-square)](https://github.com/itooken/fdevo-carpet-addition/releases)

**[⬇ 下载最新版](https://github.com/itooken/fdevo-carpet-addition/releases/latest)** — 把 jar 丢进 `mods/` 就能用（需要 Fabric Loader 0.20.1+、Carpet 26.3、Java 25）。

fdevo 的 Carpet 附属模组（Fabric / Minecraft 26.3）。通过 Carpet 的 `CarpetExtension` API 注册一组自己的规则，
规则命令是 `/carpet <规则>`（0.39.0 起并入 Carpet 主管理器）与 `/fca`（本模组自己的入口），配置持久化到 `world/carpet.conf`（旧的 `world/fca.conf` 首次启动自动迁移）。

## 依赖

- Minecraft 26.3 + Fabric Loader >= 0.19.5
- [Carpet](https://modrinth.com/mod/carpet) >= 26.3（`fabric-carpet-26.3`，仅编译期需要；运行时由 Carpet 提供）
- Fabric API
- 可选：[Litematica](https://modrinth.com/mod/litematica) + [MaLiLib](https://modrinth.com/mod/malilib)（投影容器界面）、[Fdevo Auxiliary Function](https://github.com/itooken)（中键快捷键挂在它的「FCA」配置标签里）

## 构建

需要 **JDK 25**（工程用自带的 Gradle 9.5.1 wrapper，`options.release = 25`）。

编译期还要往 `libs/` 放四个 jar（这些 jar 不进仓库，体积和许可都不合适）：

| 文件 | 用途 | 从哪来 |
| --- | --- | --- |
| `fabric-carpet-26.3.jar` | `CarpetExtension` / `SettingsManager` API | Modrinth 的 Carpet 26.3 |
| `litematica-fabric-26.3-0.29.1.jar` | 投影容器界面（`client/ProjectedContainers` 直接引用它的类） | Modrinth 的 Litematica |
| `malilib-fabric-26.3-0.30.2.jar` | Litematica 的依赖，编译期要能解析 | Modrinth 的 MaLiLib |
| `minecraft-merged.jar` | 26.3 的合并 jar；`build.gradle` 里有个补救任务会用它覆盖 loom 缓存里那个空 jar | loom 的 `minecraftMaven` 缓存，或自己用 loom 生成一份 |

```sh
gradlew.bat build          # Windows
./gradlew build            # Linux / macOS
```

产物：`build/libs/fdevo-carpet-addition-0.41.0.jar`，丢进 `mods/` 即可。

> 只想编服务端那部分、暂时不想要投影容器界面的话，可以删掉 `src/main/java/com/fdevo/carpetaddition/client/` 下的
> `ProjectedContainers` / `ProjectedContainerScreen` / `FcaProjectionApi` 三个类，以及 `build.gradle` 里 litematica/malilib
> 那两行 `compileOnly files(...)`。

## GitHub 发布

仓库里带了 `tools/gh-publish.gradle`（不依赖 git / gh 命令行，直接走 REST API）：

```sh
gradlew.bat ghPublish -PghOwner=<用户名> -PghRepo=fdevo-carpet-addition -PghTokenFile=tools/.gh-token -PghTag=v0.41.0
```

`tools/.gh-token` 里放一行 classic PAT（`repo` 权限），该文件已被 `.gitignore` 忽略。
任务会建仓库（不存在时）、把源码提交成一次 commit、建 tag 并发 Release，把 `build/libs` 里的 jar 作为附件上传。


## 已实现的规则

| 规则 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `safeElytra` | boolean | `false` | 鞘翅滑翔时免疫撞墙伤害（`fly_into_wall`），速度再快也不掉血 |
| `mineableEndPortalFrame` | boolean | `false` | 末地传送门框架可挖掘，硬度 50（黑曜石），玩家挖掉后掉落框架本体 |
| `customizedEndPortal` | boolean | `false` | 末地传送门方块可挖掘，硬度 50（黑曜石），对应 AMS 的 `customizedNetherPortal` |
| `manualOxidation` | boolean | `false` | 主手水瓶 + 潜行 + 右键未涂蜡的铜制方块，强制推进一个氧化阶段；生存模式消耗水瓶、留玻璃瓶 |
| `infiniteWaterBottle` | boolean | `false` | 无限水瓶：副手拿水桶（只当凭证，不扣）时，主手水瓶使用不消耗；`manualOxidation` 的水瓶也一起免消耗 |
| `dyedTerracotta` | boolean | `false` | 1 陶瓦 + 1 染料 → 1 对应颜色陶瓦；8 个染色陶瓦（16 色任选，可混色）+ 1 染料 → 8 个目标颜色（整组改色）；染料右键陶瓦方块就地染色。规则关掉时 32 条配方整包卸载 |
| `infiniteBeacon` | boolean | `false` | 所有玩家常驻信标的 6 种效果：速度/急迫/抗性/跳跃提升/力量 II 级、生命恢复 I 级，时长无限 |
| `endPortalFrameRecipe` | boolean | `false` | 末地传送门框架可合成：3 末影之眼 / 黑曜石+下界之星+黑曜石 / 3 末地石 → 1 个框架；关掉规则即卸载该配方 |
| `fdevoEndGateway` | boolean | `false` | 可生成的末地折跃门：按原版摆法铺 12 格基岩（`y=±1` 十字 5 格、`y=±2` 柱心各 1 格）、中间放一个龙蛋，拿打火石右键龙蛋即生成一个末地折跃门；基岩不齐时右键不生效 |
| `mineableEndGateway` | boolean | `false` | 末地折跃门方块可挖掘：硬度 50（黑曜石），必须用镐子挖，挖掉不掉落方块 |
| `endGatewayItemMirror` | boolean | `false` | 折跃门掉落物镜像传送：从哪个面进就从目标折跃门的对面出（上面进→下面掉、左边进→右边出），六个面都是镜像，运动方向不变。只对掉落物生效；实现上在 `EndGatewayBlock#entityInside` 的 HEAD 接管（原版固定从目标折跃门底边中心出，且掉落物下沉太快常常来不及触发原版的传送计时）。出口那一格被实心方块堵住时会顺着同方向再挪一格（最多 3 格），挪不出去就交还原版 |
| `customEndGateway` | boolean | `false` | 龙蛋折跃门：龙蛋用铁砧改成**任意名字**、按原版摆法在四周摆好 **12 格基岩**，拿打火石右键即变末地折跃门。**同名配对**：同维度里两枚同名的龙蛋各开一扇门就互传，多出来的同名门先空着（末地维度里仍走原版自己找出口），异名永不配对。颜色由名字算出来（同名同色）：服务端把名字和颜色塞进方块实体 update tag（`TheEndGatewayBlockEntityMixin` 的 `fca_gateway_kind` / `fca_gateway_color`），客户端 `TheEndGatewayRendererMixin` 在 `extractRenderState` 之后改 `EndGatewayRenderState#color` 给光柱染色；亮灭节奏不碰——原版只在门刚生成（10 秒）和每次穿门后的 40 tick 冷却里把 `height` 写成非 0，所以彩色光柱也只在「生成」和「传送瞬间」闪，`EggGatewayBeam` 在同样这两个时刻补同色粉尘。名字靠 `Block#setPlacedBy` 记进世界存档（龙蛋没有方块实体，放置后名字本身会丢），配对用 `TheEndGatewayBlockEntity#setExitPosition` 双向写 `exit_portal`、不设 `ExactTeleport`。维度限制见 `customEndGatewayDimension` |
| `customEndGatewayDimension` | string | `end` | 龙蛋折跃门允许生成的维度：`end` / `nether` / `overworld` / `any`。只限制「能不能用打火石把龙蛋点成折跃门」，已经开好的门在任何维度都照常互传 |
| `barrierRecipe` | boolean | `false` | 屏障方块可合成：8 个红色染色玻璃围一圈 + 中间 1 基岩 → 1 个屏障方块（有序）；关掉规则即卸载该配方 |
| `lightBlockRecipe` | boolean | `false` | 光源方块可合成：荧石 + 菌光体 + 海晶灯 + 赭黄/珠光/青翠蛙明灯，六种各一个 → 1 个光源方块（无序）；关掉规则即卸载该配方 |
| `observerZone` | boolean | `false` | 局部禁用侦测器：手持选区工具左/右键点两个方块，围出的立体区域里侦测器不再收发信号（再选一次覆盖旧区域） |
| `observerZoneWand` | string | `"minecraft:wooden_pickaxe"` | 选区工具的物品 id，可换成任意物品；只在 `observerZone` 开着时生效 |
| `chunkTicketView` | boolean | `false` | 区块加载范围显示：把被加载票覆盖的区块（力场加载、传送门、末影珍珠，以及 AMS 那类音符盒/钟/活塞方块加载器）推给客户端，由生存助手画成方块格；玩家视距内的区块不算 |
| `fixedVaultLoot` | string | `""` | 固定宝库产出：留空 = 原版随机；填一个物品 id（如 `minecraft:diamond`）= 所有宝库只产出这一种物品，预览和奖励都固定 |
| `betterWrench` | boolean | `false` | 更好的扳手：副手拿镐子、主手空手右键方块，把方块转个方向（先走 Carpet 的旋转规则，认不出来再按 `facing` / `axis` / `rotation` 属性轮换，箱子、熔炉、漏斗也能扳） |
| `betterFluidPlacement` | boolean | `false` | 更好的放置流体：副手拿冰、主手水桶放水；副手拿岩浆块、主手岩浆桶放岩浆。桶不消耗，改成扣副手的冰 / 岩浆块各一个 |
| `betterStripping` | boolean | `false` | 更好的去皮与雕刻：副手拿斧头、主手原木右键放下即变去皮原木；副手拿剪刀、主手南瓜放下即变雕刻南瓜 |
| `noAirborneMiningPenalty` | boolean | `false` | 禁止空中挖掘惩罚：脚离地时不再把挖掘速度除以 5（跳跃、梯子/脚手架、被活塞推起时与站地上一样快） |
| `noSubmergedMiningPenalty` | boolean | `false` | 禁用水下挖掘惩罚：眼睛在水里时不再乘 `submerged_mining_speed`（0.2），水下与陆上一样快 |
| `shulkerPickup` | boolean | `false` | 方块掉落物直接进背包：优先同物品的普通潜影盒 → 空普通潜影盒 → 背包；染色盒/改名盒不塞（移植 carpet-hao 的做法：挖方块期间标记玩家，`ServerLevel#addFreshEntity` 时截住掉落物） |
| `silkTouchSpawner` | boolean | `false` | 精准采集刷怪笼：带精准采集的镐挖掉刷怪笼，掉出一个刷怪笼并保住里面的生物、刷怪延迟、亮度/距离范围；放回去原样恢复，物品提示能看到刷的是什么。创造模式、没有精准采集、或者不是镐时不掉。实现上两处 hook：`Block#playerDestroy` 的 HEAD 取方块实体数据，`BlockItem#updateCustomBlockEntityTag` 的 HEAD 绕过原版 `OP_ONLY_CUSTOM_DATA`（刷怪笼要求「创造 + 管理员权限」才写数据）的限制。 |
| `tuffGenerator` | boolean | `false` | 凝灰岩刷石机：只在深暗之域里，「岩浆遇水」生成凝灰岩而不是石头 / 圆石；黑曜石不受影响 |
| `deepslateGenerator` | boolean | `false` | 深板岩刷石机：高度 -10 到 -64 之间，「岩浆遇水」生成深板岩圆石；深暗之域、繁茂洞穴、滴水石洞穴不生效 |
| `replaceFiller` | boolean | `false` | 替换投影容器填充物：开了之后客户端 `/fsa replace` 才能改投影（Litematica）里容器中的物品 |
| `replaceFillerTypes` | String | `all` | 只替换哪几类容器：`all`（默认，全部）/ `hopper` / `chest`（含陷阱箱）/ `shulker_box` / `crafter` / `dropper` / `dispenser`，可逗号多选 |
| `exitPortal` | boolean | `false` | 可生成的返回传送门：基岩上放龙蛋、主手拿打火石右键，就在这块基岩上生成一个和末地主岛一样的返回传送门（会登记进末地之战，所以能复活末影龙）；不在末地时只铺结构与末地石 |
| `infiniteTraderTrades` | boolean | `false` | 游商无限交易：每一条交易都不会被用光（不再累加 `uses`），可以一直换；只影响游商，村民补货照旧 |
| `persistentNamedTrader` | boolean | `false` | 不会消失的游商：命名后的游商不再倒计时消失；同时世界里只留一只——已有活着的游商就不再刷新，没有时才按原版倒计时与概率刷 |
| `fdevoSweeper` | boolean | `false` | 扫地机：打开即把 `sweeper_dp` 数据包装进世界并挂上，由它定时清理掉落物（倒计时血条、抬头下蹲开菜单、矿车/船白名单都在包里；间隔与提示也在那个菜单里改）；关掉会先停循环再删包 |

> `safeElytra` 走 Fabric 的 `ServerLivingEntityEvents.ALLOW_DAMAGE` 拦伤害源，不需要 mixin：
> 规则开时把玩家受到的 `fly_into_wall` 伤害直接拒绝，其它伤害（近战、火焰、摔落……）照旧。

> 末地门那两条必须用 mixin：方块的硬度是 -1（不可破坏）时，`BlockStateBase#getDestroyProgress`
> 在建进度之前就返回 0，没有事件可以拦。所以 `mixin/BlockStateBaseMixin` 在 `getDestroySpeed`
> 这一层按规则把返回值换成 50，客户端进度条、服务端判定、挖掘耗时都自动一致。
> 代价是 mod 从「零 mixin」变成「一个 mixin」，`fabric.mod.json` 里也多了 `mixins` 声明。

> 「挖了掉什么」是另一条线：`end_portal_frame` 原版没有掉落表（破坏即消失），所以
> `MineableEndPortalFrameHelper` 用 Fabric 的 `PlayerBlockBreakEvents.AFTER` 在**玩家**成功破坏后
> 补一个 `end_portal_frame` 掉落。爆炸 / 活塞 / `setblock` 都不走这个事件，不会额外刷物品；
> 创造模式破坏也不掉，和原版行为一致。末地门方块本身没有对应物品，挖掉不掉落。

> `dyedTerracotta` 的配方没有塞进 mod 自带数据包，而是**按规则开关动态生成/删除一个世界级数据包**
> （`<world>/datapacks/fca_dyed_terracotta/`）。包里是 32 条无序配方：16 条 `fca:dyed_terracotta_<颜色>`
> （普通陶瓦 + 染料）+ 16 条 `fca:recolor_terracotta_<颜色>`（8 个染色陶瓦 + 染料 → 目标颜色 8 个），改色那 16 条
> 左侧原料用标签 `#fca:dyed_terracotta`（16 种染色陶瓦，8 个格子可以混色），所以是 16 条而不是 16×15 条。原因有两个：
> mod 自带数据永远是激活的，做不到「关掉就不显示」；26.3 的 `RecipeManager` 也没有运行期加配方的
> 公开入口。开关变化时写盘 → `PackRepository#reload` → `MinecraftServer#reloadResources`，配方书、
> 合成台、JEI 看到的是同一份原版数据。包里有 `fca-pack.stamp`（模组名 + 版本），升级后内容不一致
> 会自动重建，避免旧存档里留着上一版的配方。原版那条「8 陶瓦 + 1 染料 → 8 彩色陶瓦」的九宫格配方
> 没动，所以一次只染一块时走这条规则、量大多染时走原版。
>
> 右键染色对手上的染料没有颜色限制：普通陶瓦 → 染料色，染色陶瓦 → 改色。方块已经是手中染料的
> 颜色时直接 `PASS`，**不消耗**玩家的染料（不然连点两下就白扔一个）。
>
> 改色的 8 个格子可以是 16 种染色陶瓦里的任意组合（混色也行），因为原料写的是标签而不是具体物品；
> 反过来说，玩家没法用「8 个白陶瓦 + 1 个红染料」之外的花样绕过——染料决定结果颜色，陶瓦颜色无所谓。
>
> `pack.mcmeta` 在 26.x 里只写 `pack_format` 会被判「声明支持比 81 更新的版本，却缺少 `min_format`
> / `max_format`」并走 fallback 解析（能读，但每次开服刷一条 WARN）。现在三个字段都写，`pack_format`
> 与 `min_format` 都是 `121`（`version.json` 的 `pack_version.data_major`），`max_format` 也写 121，
> 不做跨版本投机。

> `infiniteBeacon` 给的是 `duration = -1` 的无限实例，不是「每 4 秒续一次」：玩家离开信标范围、
> 甚至拆掉信标都不会掉。每个 tick 只做「缺了才补、时长或等级不对才重下」，不会每 tick 覆盖，
> 玩家自己喝的更高级药水不会被压回去；规则关掉时只摘 `duration == -1` 的那 6 种，有限时长药水不动。

> `endPortalFrameRecipe` 是三条规则里唯一的有序（`crafting_shaped`）配方：
>
> ```
> 末影之眼  末影之眼  末影之眼
> 黑曜石    下界之星  黑曜石
> 末地石    末地石    末地石     → 1 个末地传送门框架
> ```
>
> 它的包是独立的 `fca_end_portal_frame`，和染料陶瓦互不牵连：一条规则关掉不影响另一条。
> 「怎么把配方按规则挂载/卸载」这件事已经抽到 `helpers/recipepack/RecipePacks.java`，
> 两条规则都只负责生成「相对路径 → JSON」这张表，写盘/删除/重载/版本戳由公共代码处理。
> 多包并存时每个包各自判断，互不覆盖。

> `observerZone` 是唯一一条**带 mixin 的运行时规则 + 客户端联动**：
>
> * 选区：主手拿 `observerZoneWand`（默认木镐）的左键点第一个方块、右键点第二个方块。
>   左键拦 `AttackBlockCallback` 返回 `InteractionResult.FAIL`，所以选点时不会真的挖掉方块；
>   右键拦 `UseBlockCallback` 返回 `SUCCESS`，不会打开工作台、也不会给羊剪毛。
>   修选区要 `op`（`Permissions.COMMANDS_GAMEMASTER`，等价 op 2）。
> * 判定：`mixin/ObserverBlockMixin` 在 `tick` / `updateShape` / `updateNeighborsInFront` /
>   `getSignal` / `getDirectSignal` / `onPlace` / `affectNeighborsAfterRemoval` 七个入口上提前返回
>   （`getSignal` / `getDirectSignal` 返回 0），所以区域里的侦测器既不自己翻转、也不会给红石线供电。
> * 区域只有**一个**，再选两点就覆盖；存在 `world/data/fca_observer_zone.dat`（`SavedData`），
>   重启服务器后自动恢复并唤醒区域内的侦测器（扫到 `REFRESH_LIMIT = 262144` 个方块为止）。
> * 清除选区：`/fca cl`（需要 op 2 级；旧写法 `/fca zone clear` 也还能用）。它会清内存与存档、广播空载荷让生存助手把框擦掉，
>   再把旧区域里的侦测器重新排一次 tick，让它们立刻恢复收发信号。
> * 框是生存助手画的（`ObservableZonePayload` → `ServerPlayNetworking`）：fca 只在「客户端且装了
>   生存助手」时让位不注册通道，避免两边抢同一个通道；专用服务端照常注册并广播，只装 fca 的客户端
>   收不到也不会崩。框的颜色和开关在生存助手的配置菜单里（`显示侦测器选区` / `侦测器选区颜色`）。
> * 选区工具也能在生存助手的配置里改（`侦测器选区工具`，默认木镐）：它改完会替你发一条
>   `/fca observerZoneWand <id>`，这条规则是会话值，写进 `world/fca.conf` 还是要
>   `/fca setDefault observerZoneWand <id>`（或者点聊天栏里的 `[Change permanently?]`）。

> `infiniteWaterBottle` 是「副手凭证」型规则：
>
> * 拦截点在 Fabric 的 `UseItemCallback`（玩家主动触发用物品那一刻），不在 `ItemStack#shrink`——
>   后者是全局的，会把炼药、投掷、发射器里所有水瓶一起变成无限。
> * 判据三条同时成立：规则开着、主手是水瓶（`Items.POTION` + `POTION_CONTENTS.is(Potions.WATER)`）、
>   副手是 `Items.WATER_BUCKET`。命中时只播喝水音效并返回 `SUCCESS`，物品栏一格都不动。
> * 副手水桶**只是凭证**：不消耗、也不会换成空桶。想无限就得一直举着它。
> * `manualOxidation` 复用它：`InfiniteWaterBottleHelper.keepOnUse(player)` 为真时水瓶不扣、
>   方块照样推进；这时播的是喝水声而不是倒空瓶声（`BOTTLE_EMPTY`），一听就知道有没有生效。
> * 创造模式下本来就 `instabuild` 不扣物品，测这条规则要 `gamemode survival`，否则等于没测。

> `chunkTicketView` 是另一种「服务端算、客户端画」：
>
> * 服务端不跟踪「哪些区块是加载的」这种易变状态，而是直接读每个维度自己的加载票表
>   （`ServerChunkCache#ticketStorage`，靠 `ServerChunkCacheAccessor` 取值），
>   并按 `TicketStorage#tickets` 的整张表（`TicketStorageAccessor`）逐个票还原覆盖范围。
> * 一张票只记在**中心区块**上，覆盖半径藏在票级别里：`级别 = 33 - 半径`
>   （见原版 `TicketStorage#addTicketWithRadius`）。所以这里用 `33 - level` 反推半径再铺成方块，
>   力场加载那种「一个票管 5×5」的范围才是对的。
> * 只认「非玩家」的票：跳过 `player_loading` / `player_simulation` / `unknown` / `spawn_search`，
>   以及 id 以 `player_` 开头的类型——玩家视距撑起来的区块本来就在视野里，画出来没信息量。
> * 每 10 tick 收一次、内容指纹没变就不发包；规则切换时立刻推一份（关掉推空包，客户端自己把框擦掉）。
>   一次最多 4096 个区块（`ChunkTicketViewPayload.MAX_CHUNKS`），真遇到超大范围宁可截断也不塞爆网络。

> `fixedVaultLoot` 拦的是宝库开锁的两条路：
> * `VaultBlockEntity$Server#resolveItemsToEject`（真正弹出来的奖励）和
>   `#getRandomDisplayItemFromLootTable`（没解锁时外面循环展示的预览）都从同一张奖励表随机，
>   所以 `mixin/VaultBlockEntityMixin` 在两者的 `RETURN` 处一起替换。只拦奖励的话，
>   预览还是随机的，看起来像「没生效」。
> * 规则值是字符串：空 = 原版随机。Carpet 把 `/fca fixedVaultLoot ""` 原样存成两个引号字符，
>   所以 `FixedVaultLoot` 也把 `""` / `''` 当成空处理，不然玩家一清空就变成「不认识的 id」。
> * 填错 id 不会炸：按原版随机走，只在日志里留一条 `fixedVaultLoot: unknown item id ...`。
> * 产出数量照奖励表那一格（一般 1 个），不做倍率。

> `betterWrench` 复用 Carpet 自己的旋转逻辑，而不是重写一套：
> * 调的是 `carpet.helpers.BlockRotator#flipBlock`（`flippinCactus` 用的同一个函数），
>   不是 `flipBlockWithCactus`——后者会再检查 `CarpetSettings.flippinCactus` 和主手仙人掌，
>   等于把 Carpet 那条规则绑回来。
> * 触发条件是「副手镐子 + 主手空手」，不需要潜行；镐子认物品标签 `minecraft:pickaxes`，
>   模组注册进标签的镐子也算。
> * 顺时针/逆时针跟着视线走（Carpet 原逻辑），所以同一个方块从不同面点会转不同方向；
>   `oak_log` 这种切轴的顺序是 Y → X → Z。
> * `flipBlock` 只服务端调用，客户端直接返回成功，避免「本地预测改方块再被服务端打回来」。
> * 转不了的方块（箱子、工作台…）一律放行，原版交互照旧。

> 两条「挖掘惩罚」规则都只动 `Player#getDestroySpeed` 里各自那一个乘数，互不影响，也都不碰别的：
> * `noAirborneMiningPenalty`：原版 `if (!onGround()) f /= 5.0F;` —— 在 `getDestroySpeed`
>   的 `RETURN` 处把结果乘回 5（等于没衰减）。
>   **不能**用 `@ModifyConstant` 改那个 `5.0F`：carpet-dds-addition 也用 `@ModifyConstant` 改同一个常量，
>   Mixin 只允许一个，我们那个注入会被直接跳过（日志 `@ModifyConstant conflict. Skipping ...NoAirborneMiningPenaltyMixin`），
>   规则静默失效。改成拦截返回值就不会和它抢注入点；如果检测到 dds 的这条规则也开着，
>   我们就什么都不做（它已经把除数改成 1 了，再乘 5 会快 5 倍）。
>   > 移植自 carpet-dds-addition 的 `noAirborneMiningPenalty`（规则名一致，两个 mod 可以互换着开）。
> * `noSubmergedMiningPenalty`：原版 `if (isEyeInFluid(WATER)) f *= SUBMERGED_MINING_SPEED.getValue();`
>   —— 用 `@Redirect` 把这一处 `AttributeInstance#getValue()` 的返回值换成 `1.0`。
>   不去改属性本身，是因为属性是玩家共享状态（会影响水下速掘等一切读它的地方），
>   而这里只想影响挖掘速度这一个乘数。规则关掉时水下速掘照常生效。
> * 两条都要客户端也生效：挖掘进度是客户端预测 + 服务端权威，只改服务端会出现
>   「客户端还在挖、方块已经掉了」的错位。

> `shulkerPickup` 移植自 carpet-hao 的「方块掉落物直接进入物品栏」，再按潜影盒的要求重做：挖掉的方块掉落物不落地，直接进背包。
> * carpet-hao 的做法是在 `ServerLevel#addFreshEntity` 上截住物品实体，靠「正在挖方块的是谁」这一个线程内标记来判断；
>   这里照搬：`ServerPlayerGameMode#destroyBlock` 的 HEAD/RETURN 开关 `ThreadLocal<ServerPlayer>`（`ShulkerPickupHelper.beginBreaking/endBreaking`），
>   窗口正好覆盖「方块被挖掉 → 掉落生成」这一段。
> * 只在这个窗口里动手：爆炸、漏斗、生物掉落、命令生成的物品实体都不受影响。
> * 顺序固定：① 背包里已有同种物品、那一摞没满的**普通潜影盒**；② 完全空的普通潜影盒；③ 进背包；
>   背包也满 → 物品实体照常生成（掉在地上）。
> * **不塞染色盒、不塞改过名的盒**：染色潜影盒是另一种物品（`light_blue_shulker_box` 之类），天然进不了候选；
>   改名盒靠 `!stack.has(DataComponents.CUSTOM_NAME)` 排除。
> * 只写物品栈的 `minecraft:container` 组件（盒子的位置、耐久、锁都不动），盒子空了会删掉该组件，与普通空盒一致。
> * 一摞只收进去一部分时，剩下的仍然作为物品实体正常生成，不会凭空消失。
> * 客户端不参与：掉落生成与背包写入都在服务端。

> `tuffGenerator` 移植自 carpet-hao 的「雪地方解石」，把「雪地」换成了「深暗之域」、产物换成了凝灰岩：
> * 原版把岩浆遇水变成固体的地方有两处：`LavaFluid#spreadTo`（岩浆往下流进水里 → 石头）与
>   `LiquidBlock#shouldSpreadLiquid`（流动岩浆旁边有水 → 圆石、源头岩浆旁边有水 → 黑曜石）。
>   两处各有一个 `Block#defaultBlockState()` 调用点，规则在两处都拦下来，换成凝灰岩。
> * 只在深暗之域生效：`level.getBiome(pos).is(Biomes.DEEP_DARK)`，按「产物要落的那一格」取群系。
> * **黑曜石不拦**：源头岩浆旁边放水得到黑曜石是常用玩法，`LiquidBlockTuffMixin` 里先看这一格是不是源流体，
>   是源就直接放行。
> * 只在服务端改方块（`setBlock(..., 3, 512)` + `levelEvent(1501)`），客户端会由服务端同步过来。

> `deepslateGenerator` 和凝灰岩刷石机是同一处注入点的另一种「分区」：
> * 高度判定按**产物落点**的 y：`-64 <= y <= -10` 才换，往上是原版石头 / 圆石，再往下到世界底部还是换。
> * 排除三个洞穴群系：深暗之域（那是 `tuffGenerator` 的地盘）、繁茂洞穴、滴水石洞穴，
>   所以两条规则同时开着也不会互相抢——深暗之域里只有凝灰岩，别处只有深板岩。
> * 同样对源头岩浆放行：源头旁边放水还是黑曜石（`level.getFluidState(pos).isSource()` 直接返回）。
> * 产物是 `minecraft:cobbled_deepslate`（深板岩圆石），不是 `deepslate`。

> `replaceFiller` 是唯一一条「服务端只管开关、活儿在客户端干」的规则：
> * 投影（Litematica）的方块实体只活在客户端内存与 `.litematic` 文件里，服务端读不到也写不进去。
>   所以服务端这边只把规则值通过 `fdevo-carpet-addition:replace_filler_state` 推给客户端。
> * 客户端命令是 **`/fsa replace`**（不是 `/fca replace`）。原因见下面那条「为什么客户端命令不叫 /fca」。
> * 玩法：`/fsa replace`（副手 = 被替换物、主手 = 替换物）、`/fsa replace grab`（把投影容器里最常见的
>   那种填充物选成被替换物，不用真的拿在手上）、`/fsa replace grab <物品 id>`、`/fsa replace <被替换物> <替换物>`。
> * 准星对着投影里的容器按**鼠标中键**（快捷键在 FAF 配置界面的「FCA」标签里，可在那里改键），会弹出这个
>   容器的格子；左键点一格就把它记成「被替换物」（效果等同放进副手），之后直接 `/fsa replace` 就行。
>   摆放带**旋转/镜像**的投影也能认：实现上不复刻 Litematica 的变换约定，而是把 4 种旋转 × 3 种镜像逐个拿
>   区域世界包围盒的尺寸做校验（90°/270° 时 X/Z 互换），再把候选容器的投影坐标映射过去比对准星位置。
> * 为什么客户端命令不叫 `/fca`：客户端命令会并进客户端自己的命令表，而原版 `ClientPacketListener#sendCommand`
>   是先拿客户端命令表解析整条命令、解析失败就直接报「错误的命令参数」并且不发给服务端。一旦客户端上有
>   `/fca` 节点而它只有 `replace`/`grab` 两个子节点，服务端 `/fca <规则> <值>` 就全被挡住——表现为
>   所有规则都开不了、分类按钮点了也报错、依赖规则开关的渲染（选区红框、区块加载范围）自然全都不出现。
>   换个根名（`/fsa`）之后，`/fca` 完全交回服务端。
> * 只改容器 NBT 里每个物品的 `id`，`Slot`/`count` 原样保留；改之前把 `.litematic` 复制一份 `.bak`，
>   改完用 `LitematicaSchematic#writeToFile(dir, baseName, true)` 落盘。
> * 没装投影时命令会回一句「没有装投影（Litematica）」，不会报错崩掉。

> `exitPortal` 是「借原版末地之战的方法」，不自己拼结构：
> * 触发条件三个都满足才动手：主手`打火石`、点到的方块是 `dragon_egg`、下面一格是 `bedrock`。
> * 在末地（`serverLevel.getDragonFight() != null`）时，用 `@Accessor` 把 `exitPortalLocation` 改成这块基岩，
>   再 `@Invoker` 调 `spawnExitPortal(true)`——和打完龙时原版做的事情完全一样，所以这块传送门就是
>   末地之战的返回门：以它为中心摆 4 个末影水晶就能复活末影龙。
> * 不在末地时退化成 `new EndPodiumFeature(true).place(...)`，只铺 3×3 传送门 + 末地石台座，不影响别处。
> * 打火石不掉耐久（这里只是当点火器用）。
> * `replaceFillerTypes` 决定只动哪几类容器：判定用方块实体自己的 `id`（`minecraft:hopper` 这种），
>   所以染色潜影盒都归 `shulker_box`、`chest` 同时含陷阱箱；默认 `all`。

> 两条游商规则：
> * `infiniteTraderTrades` 只改一处：`AbstractVillager#notifyTrade` 的第一句话 `offer.increaseUses()`。
>   规则开着且实体是 `WanderingTrader` 时跳过自增，`uses` 永远是 0，所以锁不上；经验、成就、音效照旧。
>   村民不在此列（同一个父类，靠 `instanceof` 收窄）。
> * `persistentNamedTrader` 分两半：命名后的游商在 `maybeDespawn()` 里被直接取消（倒计时不动），
>   而刷新器 `WanderingTraderSpawner#spawn` 在维度里已有活着的游商时直接返回 false——原版刷新器
>   本身并不检查「世上有没有游商」，不补这一刀会越刷越多。没命名的游商照旧到点消失。
>   写逗号组合（如 `hopper,chest`）也能用：这条规则的注解是 `strict = false`，
>   所以 `options` 只作为补全提示，不会因为写了组合就拒收。
> * `grab` 也走同一套类型过滤——只想拿漏斗里的东西，就把 `replaceFillerTypes` 设成 `hopper`。


命令用法：

```
/fca                        # 列出「非默认值」的规则 + 分类入口
/fca Feature                # 按分类看规则（也收 feature / Survival / survival / Fdevo / fdevo）
/fca safeElytra             # 查看当前值
/fca betterWrench true
/fca setDefault betterWrench true    # 写进 world/fca.conf
/fca cl                     # 清除侦测器选区（op 2 级）
```

> 分类浏览是自己补的：Carpet 只给扩展挂了「规则名 + 值」的参数节点，它在 `/fca` 里打印的
> `[Feature] [Survival] [Fdevo]` 按钮点下去会落到参数节点上报 `Unknown rule: Feature`。
> 这里挂同名字面量（大小写各一份），用规则的中文名 + 内部名 + 当前值列出来。

> `betterFluidPlacement` 不调用 `ItemStack#use`——那条路把「换桶」写成返回值
> （`InteractionResult.SUCCESS.heldItemTransformedTo(空桶)`），由调用方改主手，绕开调用方就很容易把桶弄丢。
> 这里只借原版的 `BucketItem#emptyContents`（真正放流体、放音效的那一步），射线自己用
> `ClipContext(eye, eye + view * 4.5, OUTLINE, bucket.getFluidContext(), player)` 打，主手从头到尾不动，
> 所以桶一定留得住；只有放置成功（`emptyContents` 返回 true）才扣副手那一个，创造模式不扣。
> 客户端返回 `PASS` 不预测，否则同一次右键会放两遍。

> **为什么是「放下之后再换方块」**：`BlockItem#place` 已经把朝向、能否放置、音效、
> 消耗物品全做完了，我们在它的 RETURN 处按副手物品把刚放下的方块换掉：
> 副手是斧头（`minecraft:axes`）且放的是原木（`minecraft:logs`）就换成
> `stripped_<同 id>`（名字前缀规则，木/菌柄/竹块全覆盖）；副手是剪刀且放的是南瓜
> 就换成雕刻南瓜，朝向按玩家水平朝向（和原版放雕刻南瓜一致）。
> 只在服务端替换（`context.getLevel() instanceof ServerLevel`），客户端不预测，
> 所以替换瞬间不会闪两次；放下的位置就是原版放置用的 `context.getClickedPos()`。

> **扫地机为什么不写在 Java 里**：清理、倒计时血条、聊天提示、抬头下蹲开菜单、
> 每个玩家的静音标签、矿车/船白名单，原本就是 `sweeper_dp` 这一套函数在做。
> 复制一份逻辑进 Java 只会两边越走越远，所以规则开关直接=「这个数据包装不装」：
> 打开时把 jar 里带的那份包写进 `<世界>/datapacks/fca_sweeper/`（走 `RecipePacks` 的建包/版本戳/重载流程），
> 重载完成后调 `function sweeper:start` 启动循环；间隔、提示、音效全部用数据包自己的设置，
> 在游戏里抬头下蹲开菜单就能改（`sweeper_dp` 自带 10 秒到 5 分钟七档预设），所以 mod 这边不再单独开规则。
> 关掉时先用记分板把循环停掉（`#state=0` + 清 `sweeper:loop` 计划），再删包、顺手清掉六个 `sweeper.*`
> 记分板目标，保证下次安装不会撞「目标已存在」。
> `/fca sweeper now` 只是 `function sweeper:sweep` 的快捷方式。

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


## 从 0.1.0 升级（配置自动迁移）

0.1.0 的命令是 `/fdevocarpet`、规则名带 `fdevo` 前缀、配置写在 `world/fdevocarpet.conf`。现在都改了：

| 旧 | 新 |
| --- | --- |
| `/fdevocarpet ...` | `/fca ...` |
| `world/fdevocarpet.conf` | `world/fca.conf` |
| `fdevoSafeElytra` | `safeElytra` |

服务器第一次加载时会自动迁移（照 Carpet TIS Addition 的 `SettingsMigration` 做法）：

1. 只在「旧文件存在、新文件不存在」时触发，绝不覆盖已经调好的新配置；
2. 旧文件改名为 `world/fdevocarpet.conf.bak` 留档；
3. 迁移完立刻把值应用到当前这次启动，不用重启两次；
4. 日志会打 `[fca] migrated N settings from fdevocarpet.conf to fca.conf`。

另外，**规则被删掉后留在 `fca.conf` 里的旧键会自动清理**（`helpers/ConfigPrune.java`）：
加载时把本 manager 认不出的 `规则名 值` 行摘掉，注释与顺序保持原样，改写前留一份
`world/fca.conf.bak`，并打 `[fca] pruned N obsolete setting(s) from fca.conf: ...`。
没有要删的键时不写盘。注意 Carpet 自己在读配置阶段仍会先打一行
`[CM]: ... Setting <名> is not a valid rule - ignoring...`，那是 Carpet 的正常提示，清理发生在其后。

## 加一条新规则

1. 在 `FdevoSettings` 里加字段：`public static`、非 `final`、类型 `boolean/int/double/String`，加 `@Rule`。
   字段名就是规则名，**不要**加模组前缀（命令已经是 `/fca`，规则再叫 `fcaXxx` 只是多敲字）。
2. 在 `src/main/resources/assets/fdevo-carpet-addition/lang/{en_us,zh_cn}.json` 加翻译键：
   `fca.rule.<字段名>.name` / `.desc`（分类键是 `fca.category.<分类小写>`）。
3. 行为放进 `helpers/rule/<规则名>/`，在 `FdevoCarpetExtension.onRuleChanged` 的 switch 里加一个 case。
   （规则一多就把行为留在 `FdevoSettings` 里，很快就会变成一团，这是 TIS / AMS 都踩过的坑。）
4. 如果这条规则改名，记得在 `helpers/SettingsMigration.RULE_RENAMES` 里补一行旧名 → 新名。
5. 如果新规则是「配方类」（要能随规则开关显隐），**不要**往 `src/main/resources/data/` 里写配方——
   那条路关不掉。在 `helpers/rule/<规则名>/` 建一个类，`buildFiles()` 返回「相对路径 → JSON」表，
   `sync(server)` 里调 `RecipePacks.sync(server, "<包名>", FdevoSettings.<规则>, files)`，然后在
   `FdevoCarpetAddition` 的 `SERVER_STARTED` 与 `FdevoCarpetExtension.onRuleChanged` 各接一行。
   一条规则一个包，互不覆盖；包内自带 `fca-pack.stamp`，模组升级后自动整包重建。

### 怎么验证一条配方真的能合

`/recipe give` 只能证明「配方被解析并注册了」，证明不了原料摆对了。最省事的端到端验证是用**合成器**：
`/setblock` 一个 `minecraft:crafter`、`/item replace block <pos> container.<0-8> with <物品>` 摆原料、
正上方放红石块触发，产物会作为掉落物弹出来，`/data get entity @e[type=item,limit=1]` 就能看到物品 id 与数量。
这比开客户端点 GUI 快得多，走的还是服务端真正的 `RecipeManager`——标签引用、混色原料、有序图案都能一起验掉。

## 注意

- `SettingsManager` 的 identifier 决定命令名、配置文件名、翻译键前缀三件事，这里统一是 `fca`。
  **不能**用 `fdevo`：同作者的 `fdevo-survival-assistant` 已经占了 `/fdevo`，Carpet 会因为命令撞名打印
  `Failed to add settings command ... masking previous command` 并且规则命令不可用。
- 26.3 的 gamerules 已重构：`net.minecraft.world.level.gamerules.GameRules`，常量无 `RULE_` 前缀
  （`GameRules.PLAYERS_SLEEPING_PERCENTAGE`），读写用 `get(...)` / `set(rule, value, server)`。
- `/fca <规则> <值>` 只改**本次会话**的值；要写进 `world/fca.conf` 得用 `/fca setDefault <规则> <值>`
  （聊天里那个 `[Change permanently?]` 就是这件事）。
- 手改 `world/fca.conf` 时别让编辑器加 UTF-8 BOM：Carpet 解析器会把首行键名读成 `\uFEFFsafeElytra`，
  那条规则静默失效。0.7.2 起在 `SERVER_STARTING` 阶段自动剥掉 BOM，并在日志里说一声；
  `ConfigPrune` 自己也会跳 BOM，只为了不把合法键当未知键删掉。

## 发布前 checklist

- [ ] `fabric.mod.json` 补 `contact`（homepage / sources / issues）——现在留空，等仓库地址确定后加：
      ```json
      "contact": {
        "homepage": "https://github.com/<你>/fdevo-carpet-addition",
        "sources":  "https://github.com/<你>/fdevo-carpet-addition",
        "issues":   "https://github.com/<你>/fdevo-carpet-addition/issues"
      },
      ```
- [ ] `icon.png` 是 128×128（已生成在 `assets/fdevo-carpet-addition/icon.png`，可用 `tools/gen_icon.py` 重画）
- [ ] `license` 与仓库里的 LICENSE 一致（当前声明 MIT）

## 目录

- `src/main/java/com/fdevo/carpetaddition/FdevoCarpetAddition.java` — mod 入口，`CarpetServer.manageExtension(...)`
- `.../FdevoCarpetExtension.java` — Carpet 扩展：解析规则类、规则变更回调、配置迁移入口、翻译加载
- `.../FdevoSettings.java` — 只放规则字段（规则名、注解、默认值）
- `.../helpers/SettingsMigration.java` — 旧配置 `fdevocarpet.conf` → `fca.conf` 迁移
- `.../helpers/ConfigPrune.java` — 清理 `fca.conf` 里已删除规则的残留键
- `.../helpers/rule/safeElytra/SafeElytraHelper.java` — 撞墙伤害拦截（Fabric `ALLOW_DAMAGE`）
- `.../helpers/rule/endGateway/EndGatewayHelper.java` — 12 格基岩 + 龙蛋 → 折跃门（Fabric 右键事件）
- `.../helpers/rule/endGateway/MineableEndGatewayHelper.java` — 折跃门方块硬度开关（配 `BlockStateBaseMixin`）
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
