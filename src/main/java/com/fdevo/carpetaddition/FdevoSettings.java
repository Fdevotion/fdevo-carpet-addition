package com.fdevo.carpetaddition;

import carpet.api.settings.Rule;
import carpet.api.settings.RuleCategory;

/**
 * 规则定义类。Carpet 只要求：字段 public static、非 final，类型是 boolean / int / double / String
 * 之一（或它们的数组形式），并用 {@link Rule} 注解。
 *
 * <p>规则名就是字段名，不要带模组前缀（命令已经叫 {@code /fca}，规则再叫 {@code fcaXxx} 只会让
 * 玩家多敲字）。名称和描述全部来自翻译键 {@code carpet.rule.<字段名>.name} / {@code .desc}，
 * 见 {@code assets/fdevo-carpet-addition/lang/*.json}。</p>
 *
 * <p>这个类只放字段。规则的行为（同步原版、广播消息、伤害拦截）放在
 * {@code helpers/rule/<规则名>/} 下，参照 Carpet TIS Addition / AMS Addition 的组织方式：
 * 规则一多，行为混在字段旁边会立刻失控。</p>
 */
public final class FdevoSettings {

    /** fdevo 自己的分类，显示名走 {@code carpet.category.fdevo}。 */
    public static final String FDEVO = "fdevo";

    private FdevoSettings() {
    }

    // ------------------------------------------------------------------
    // 规则
    // ------------------------------------------------------------------

    /**
     * 安全鞘翅：鞘翅滑翔时撞墙不掉血。
     *
     * <p>原版只在滑翔中水平撞击方块时给 {@code fly_into_wall} 伤害，且伤害量随速度平方增长，
     * 高速贴地飞行可以直接秒杀。这个规则把该伤害源整个拦掉。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.SURVIVAL}
    )
    public static boolean safeElytra = false;

    /**
     * 可生成的末地折跃门：按原版摆放铺 12 格基岩、中间放一个龙蛋，
     * 拿打火石右键龙蛋就生成一个末地折跃门。
     *
     * <p>12 格基岩的摆法与原版 {@code EndGatewayFeature} 一致（{@code y=±1} 十字 5 格、
     * {@code y=±2} 柱心各 1 格）。基岩不齐时右键不会有任何反应，避免误点普通龙蛋。
     * 生成出来的折跃门是普通折跃门方块，第一次传送时由原版自己找落点。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean fdevoEndGateway = false;

    /**
     * 折跃门掉落物镜像传送：掉落物从折跃门上面进去，就从目标折跃门的下面出来；
     * 从左边横向飞进去，就从目标折跃门的右边飞出来——六个面都按「对面」出。
     *
     * <p>原版不管从哪个面进，都固定出现在目标折跃门方块的「底边中心」
     * （{@code TheEndGatewayBlockEntity#getPortalPosition} 返回
     * {@code Vec3.atBottomCenterOf(exitPortal)}），所以横着飞进去的掉落物会莫名其妙地
     * 从下面掉出来。开启后改由 {@code EndGatewayBlock#entityInside} 第一时间接管掉落物：
     * 按它的运动主轴定出入口面，出口放到目标方块对面那一侧的外面，速度方向不变。</p>
     *
     * <p>只对掉落物生效；生物、末影珍珠等仍然是原版行为。出口那边如果是实心方块，
     * 掉落物会被卡在里面——这是「从对面出来」本身的代价，布置折跃门时留出空间即可。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean endGatewayItemMirror = false;

    /**
     * 末地折跃门玩家传送冷却：开启后同一个玩家穿过任意折跃门，40 tick（2 秒）内不会再被任何折跃门传送。
     *
     * <p>原版的冷却记在<b>方块</b>身上（{@code TheEndGatewayBlockEntity#teleportCooldown}），
     * 所以换一扇门就能立刻再穿；Carpet Igny 的 {@code endGatewayPortalNoCooldown} 更是把这段方块冷却
     * 直接去掉。本规则换成记在<b>玩家</b>身上：两条规则可以同时开，一个是「门」，一个是「人」，
     * 互不冲突。</p>
     *
     * <p>只拦「再进一次」：第一次进折跃门照常被传送；已经挂上的传送也不会被取消
     * （原版是 {@code setAsInsidePortal} 之后在玩家自己的 tick 里完成的）。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean endGatewayPlayerCooldown = false;

    /**
     * 龙蛋折跃门：把龙蛋用铁砧改成任意名字，按原版摆法在四周摆好 12 格基岩，
     * 再拿打火石右键它，龙蛋就会原地变成末地折跃门。
     *
     * <p>同名配对：同维度里两枚同名的龙蛋各开一扇门，这两扇门就互相传送（双向写
     * {@code exit_portal}）；多出来的同名门先空着——空着的门在末地维度里仍会走原版
     * 「自己找个出口」的逻辑。异名的门永远不会配到一起。</p>
     *
     * <p>名字是摆下去那一刻记的：龙蛋没有方块实体，改名信息在放置后就丢了，
     * 所以 {@code Block#setPlacedBy} 里会把「坐标 → 名字」写进世界存档
     * （{@code data/fdevo/egg_gateways.dat}），重启后依然有效。</p>
     *
     * <p>颜色由名字算出来（同名同色）：服务端把名字和颜色塞进方块实体的 update tag
     * （{@code fca_gateway_kind} / {@code fca_gateway_color}），客户端
     * {@code TheEndGatewayRendererMixin} 改 {@code EndGatewayRenderState#color} 给光柱染色；
     * {@code EggGatewayBeam} 在门刚生成、以及每次穿门后的冷却里补一层同色粉尘，
     * 亮灭节奏完全跟着原版走。</p>
     *
     * <p>生成条件：一是摆法要和原版一样（12 格基岩，见 {@code EndGatewayHelper#hasVanillaBedrockRing}），
     * 二是维度要满足 {@code customEndGatewayDimension}（默认只在末地）；条件不满足时会在动作栏
     * 提示原因，而不是像以前那样「点了没反应」。</p>
     *
     * <p>本条规则也接管了原来单独的「可挖掘的末地折跃门」（{@code mineableEndGateway}，已并入）：
     * 开启后折跃门方块可以用镐挖掉，硬度按黑曜石算，挖掉不掉落方块。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean customEndGateway = false;

    /**
     * 龙蛋折跃门允许生成的维度：{@code end}（默认，只在末地）、{@code nether}、{@code overworld}、
     * {@code any}（三界都能开）。
     *
     * <p>只限制「能不能用打火石把龙蛋点成折跃门」；已经开好的门在任何维度里照常互传。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE},
            options = {"end", "nether", "overworld", "any"},
            strict = true
    )
    public static String customEndGatewayDimension = "end";

    /**
     * 末地传送门框架可挖掘，硬度按黑曜石算。
     *
     * <p>原版 {@code end_portal_frame} 的硬度是 -1（创造以下完全挖不动）。开启后通过
     * {@code BlockBehaviour.BlockStateBase#getDestroySpeed} 的 mixin 把它的硬度替换成
     * 50（黑曜石），客户端与服务端走的是同一个方法，所以挖掘进度条和实际耗时都一致。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.SURVIVAL}
    )
    public static boolean mineableEndPortalFrame = false;

    /**
     * 客制化末地门：末地传送门方块（{@code end_portal}）可挖掘，硬度按黑曜石算。
     *
     * <p>对应 Carpet AMS Addition 的 {@code customizedNetherPortal}：那边是让地狱门方块可挖，
     * 这里换成末地门方块。末地门方块不像地狱门那样有 {@code updateShape} 自毁逻辑，
     * 所以只需要改硬度——挖掉之后传送门自然缺一块，不会连锁消失。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.SURVIVAL, RuleCategory.FEATURE}
    )
    public static boolean customizedEndPortal = false;

    /**
     * 手动氧化铜制方块：主手拿水瓶、按住潜行、右键没涂蜡的铜制方块，强制推进一个氧化阶段。
     *
     * <p>原版铜的氧化是随机的（{@code ChangeOverTimeBlock} 按概率推进），想快速做出氧化程度不同的
     * 建筑只能靠大量摆放赌概率。开着这条规则就多一个可控手段：斑驳 → 斑驳 → 锈蚀 → 氧化，
     * 每次右键正好一级，涂过蜡的方块不受影响（涂蜡本来就是为了锁死氧化）。</p>
     *
     * <p>生存模式消耗这瓶水（留一个玻璃瓶），创造模式不扣。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean manualOxidation = false;

    /**
     * 无限水瓶：副手拿着水桶时，主手的水瓶怎么用都不消耗。
     *
     * <p>是给「手动氧化铜制方块」配的省料规则：那条规则每推进一级氧化就要喝掉一瓶水，
     * 大面积施工时得背一整箱水瓶。开着这条之后，副手挂一桶水，主手那瓶水就变成取之不尽，
     * 不管是本规则的氧化，还是原版把水瓶当消耗品的场合，都不会扣掉。</p>
     *
     * <p>副手的水桶只是凭证，不会被扣、也不会变成空桶——这条规则承诺的是「水瓶无限」，
     * 不是「水桶无限」。副手没有水桶时，一切照旧消耗。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE, RuleCategory.SURVIVAL}
    )
    public static boolean infiniteWaterBottle = false;

    /**
     * 染料陶瓦：1 个普通陶瓦 + 1 个染料 → 1 个对应颜色的陶瓦（无序配方），
     * 也可以拿染料直接右键地上的普通陶瓦就地染色。
     *
     * <p>原版只有「8 陶瓦 + 1 染料 → 8 彩色陶瓦」的九宫格配方，想做零星几块颜色陶瓦就得凑满 8 个；
     * 这条规则补的是 1:1 的小批量做法。配方本身放在一个世界级数据包里，关掉规则就整包删除，
     * 所以配方书与 JEI 里也不会留下「合成不了的空配方」。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean dyedTerracotta = false;

    /**
     * 无限增益：开启后所有玩家常驻信标的 6 种效果——速度、急迫、抗性提升、跳跃提升、力量
     * 都是 II 级，生命恢复保持 I 级，时长无限（原版 {@code duration = -1}）。
     *
     * <p>原版信标要搭金字塔、要被范围覆盖、离开就掉；这条规则把「满级信标的作用」变成常驻状态，
     * 适合建筑服 / 创造服这类不需要药水经济的场景。规则关掉时只摘掉我们给的无限实例，
     * 玩家自己喝的有限时长药水不受影响。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE, RuleCategory.SURVIVAL}
    )
    public static boolean infiniteBeacon = false;

    /**
     * 末地传送门框架可合成：3 末影之眼 / 黑曜石 + 下界之星 + 黑曜石 / 3 末地石 → 1 个末地传送门框架。
     *
     * <p>原版框架只长在要塞里、总数固定，做刷怪塔或装饰时不够用。配方同样放在世界级数据包里，
     * 关掉规则就整包删除，配方书里不会留下看不见原料的条目。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE, RuleCategory.SURVIVAL}
    )
    public static boolean endPortalFrameRecipe = false;

    /**
     * 屏障方块可合成：8 个玻璃围一圈、中间 1 个基岩 → 1 个屏障方块（有序配方）。
     *
     * <p>屏障原版只在创造模式里能拿；这条规则给一条代价明确的路子，做地图分区、
     * 建筑封边时不用来回切创造。配方同样放在世界级数据包里，关掉规则就整包删除。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE, RuleCategory.SURVIVAL}
    )
    public static boolean barrierRecipe = false;

    /**
     * 光源方块可合成：六种发光方块（荧石 / 菌光体 / 海晶灯 / 三种蛙明灯）各一个 → 1 个光源方块（无序配方）。
     *
     * <p>光源方块是地图作者的调光电筒（可调 0-15 亮度、不可见），原版只能创造模式拿。
     * 要求集齐六种照明装饰，等于给「跑过下界、深海、青蛙」的存档一个奖励，不改变资源曲线。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean lightBlockRecipe = false;

    /**
     * 局部禁用侦测器：拿选区工具（默认木镐）左键点第一个角、右键点第二个角，
     * 这两个角围成的立方体里，侦测器不再 tick、不再响应邻居更新、也不再输出红石信号。
     *
     * <p>线框的渲染在 fdevo-survival-assistant 那边：同一个立方体，客户端用它的配置色画红线框。
     * 规则只负责服务端判定——不装生存助手也能用，只是看不见框。</p>
     *
     * <p>区域只有一个（再选一次就覆盖），存在世界存档里（{@code observer_zone} SavedData），
     * 重启后仍在。左键选角时不会把方块挖掉、右键也不会打开容器，选区工具被规则独占。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean observerZone = false;

    /**
     * 局部禁用侦测器的选区工具，物品 id。默认木镐。
     *
     * <p>改名或换成别的物品后，旧工具立刻失效（每次点击都按当前值比对）。
     * 生存助手的设置界面里改这一项会代发 {@code /fca observerZoneWand <id>}，两边不会打架。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static String observerZoneWand = "minecraft:wooden_pickaxe";

    /**
     * 区块加载范围显示：把「被加载票覆盖的区块」推给客户端，由生存助手画成橙色方块格。
     *
     * <p>只统计非玩家的加载票——力场加载、传送门、末影珍珠，以及 AMS 那类方块加载器
     * （音符盒/钟/活塞）撑起来的范围。玩家视距内本来就会加载的区块不算，否则整片视野都会被涂满。</p>
     *
     * <p>服务端只负责收集与推送（每 10 tick 一次，内容不变就不发），画不画、什么颜色
     * 全在客户端：生存助手「渲染」页的「显示区块加载范围」。所以关掉这条规则等于让客户端
     * 收不到数据，框会立刻消失，不用重连。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean chunkTicketView = false;

    /**
     * 固定宝库产出：空字符串 = 原版随机产出；填一个物品 id = 所有宝库只产出这一种物品。
     *
     * <p>宝库（vault）开一次要走两条路径：解锁时外面循环展示的「预览物品」和真正弹出来的奖励。
     * 两条都拦，否则预览还是随机的、看起来像没生效。</p>
     *
     * <p>产出数量按原版奖励表里那一格给（一般 1 个），不做倍率；填错 id 时按原版处理，
     * 并在日志里留一条警告，避免打错字就静默变成「什么都没变」。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static String fixedVaultLoot = "";

    /**
     * 更好的扳手：副手拿镐子、主手空手右键方块，把方块转个方向。
     *
     * <p>移植自 AMS 的「仙人掌扳手」那一套旋转行为（本质是 Carpet 的 {@code flippinCactus}）：
     * 原木切轴、楼梯换朝向、漏斗/发射器/观察者转面、床与铁轨转 90° 等。区别只在触发方式——
     * Carpet 原生要主手拿仙人掌，这里改成副手挂镐子、主手空手，而且不用潜行。</p>
     *
     * <p>镐子只要是物品标签 {@code minecraft:pickaxes} 里的都认（木~下界合金、以及其它模组
     * 注册进这个标签的镐子），不做等级限制。旋转不消耗耐久，也不消耗镐子。</p>
     *
     * <p>不可旋转的方块（箱子、工作台之类）不拦截，原版交互照旧——否则空手右键一下就变成
     * 「什么都打不开」。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean betterWrench = false;

    /**
     * 禁止空中挖掘惩罚：脚离地时不再把挖掘速度除以 5。
     *
     * <p>原版 {@code Player#getDestroySpeed} 的最后一段就是这么写的：
     * <pre>
     *   if (!this.onGround()) {
     *       f /= 5.0F;
     *   }
     * </pre>
     * 所以玩家跳起来打方块、站在脚手架/梯子上打、或者被活塞推起来时，挖同一个方块要 5 倍时间。
     * 这条规则只把这个除数改成 1.0，别的（水下、工具、效率、急迫、疲劳）一律不动。</p>
     *
     * <p>移植自 carpet-dds-addition 的 {@code noAirborneMiningPenalty}（规则名保持一致，
     * 两边可以互换着开）。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.SURVIVAL}
    )
    public static boolean noAirborneMiningPenalty = false;

    /**
     * 禁用水下挖掘惩罚：眼睛在水里时不再乘 {@code submerged_mining_speed}（默认 0.2）。
     *
     * <p>原版 {@code Player#getDestroySpeed} 里：
     * <pre>
     *   if (this.isEyeInFluid(FluidTags.WATER)) {
     *       f *= this.getAttribute(Attributes.SUBMERGED_MINING_SPEED).getValue();
     *   }
     * </pre>
     * 所以水下挖同一个方块要 5 倍时间。开启后这个乘数按 1.0 算，与陆上一致；
     * 关掉时「水下速掘」等一切提升该属性的手段照常生效。</p>
     *
     * <p>只影响水下这一处乘数，工具、效率、急迫、疲劳、空中惩罚都不动。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.SURVIVAL}
    )
    public static boolean noSubmergedMiningPenalty = false;


    /**
     * 方块掉落物直接进背包：挖掉方块后掉落物不落地，先往背包里的普通潜影盒塞。
     *
     * <p>顺序固定：</p>
     * <ol>
     *   <li>背包里已经有同种物品、且那一摞没满的普通潜影盒 —— 先合并进去；</li>
     *   <li>背包里完全空的普通潜影盒 —— 再放进第一格；</li>
     *   <li>潜影盒都放不下 —— 进背包；背包也满了，掉落物才照常掉在地上。</li>
     * </ol>
     *
     * <p>染色潜影盒（另一种物品）和改过名的潜影盒一律不塞；不改盒子的位置/名字/染色/锁，
     * 只往 {@code minecraft:container} 组件里塞东西，也不会把潜影盒塞进潜影盒。</p>
     *
     * <p>只处理「玩家挖方块」这一个窗口（{@code Block#playerDestroy} 期间生成的物品实体），
     * 爆炸、漏斗、生物死亡、命令生成的掉落物都不受影响。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.SURVIVAL}
    )
    public static boolean shulkerPickup = false;

    /**
     * 精准采集刷怪笼：拿着带精准采集的工具挖掉刷怪笼，掉落刷怪笼本体，而且保住里面的生物数据。
     *
     * <p>原版刷怪笼的掉落表是空的（挖掉什么都不掉），挖掉之后方块实体也一起没了，所以这里在
     * {@code Block#playerDestroy} 阶段（方块实体还在）把 {@code SpawnerBlockEntity} 的自定义数据
     * 存进物品的 {@code minecraft:block_entity_data} 组件，再掉出一个刷怪笼。</p>
     *
     * <p>放回去时，原版 {@code BlockItem#updateCustomBlockEntityTag} 对刷怪笼有 OP 限制
     * （{@code BlockEntityTypes.OP_ONLY_CUSTOM_DATA} 里有它，要求创造模式 + 管理员权限才写数据），
     * 生存玩家放下去会变空刷怪笼；所以另有 {@code BlockItemSpawnerDataMixin} 在本规则开启时接管这一步，
     * 生物、刷怪延迟、亮度/距离范围都原样恢复，物品提示里也能看到刷的是什么。</p>
     *
     * <p>只对刷怪笼生效：创造模式不掉（和原版一致），工具没有精准采集、或者不是镐，都不掉，别的方块不受影响。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.SURVIVAL}
    )
    public static boolean silkTouchSpawner = false;

    /**
     * 凝灰岩刷石机：深暗之域里「岩浆遇水」生成凝灰岩，而不是石头 / 圆石。
     *
     * <p>原版有两处会把岩浆与水变成固体：{@code LavaFluid#spreadTo}（岩浆往下流进水里 → 石头）与
     * {@code LiquidBlock#shouldSpreadLiquid}（流动岩浆旁边有水 → 圆石）。开启后这两处都改成凝灰岩。</p>
     *
     * <p>只认深暗之域生物群系（按方块所在位置取群系判断），别的群系照旧；源头岩浆旁边放水得到的
     * 黑曜石保持不变，那是常用玩法。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean tuffGenerator = false;

    /**
     * 深板岩刷石机：地表以下（{@code y = -10 .. -64}）岩浆遇水生成深板岩圆石，而不是石头 / 圆石。
     *
     * <p>和 {@link #tuffGenerator} 是同一处注入点，但区间互补：凝灰岩只认深暗之域，深板岩只认
     * 「不是洞穴群系」的位置——深暗之域、繁茂洞穴、滴水石洞穴都被排除，所以两条规则同时开着也不会打架。</p>
     *
     * <p>黑曜石同样保持原样（源头岩浆旁边放水）。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean deepslateGenerator = false;

    /**
     * 可生成的返回传送门：基岩上摆一个龙蛋，拿打火石右键龙蛋，就在那块基岩的位置生成一座和末地主岛
     * 一样的返回传送门（基岩环 + 末地石台座 + 末地传送门方块）。
     *
     * <p>实现是「把坐标登记进末地之战 + 借原版 {@code spawnExitPortal(true)} 铺结构」，
     * 所以生成出来的传送门和主岛那座是同一段代码放的；登记之后，原版「摆 4 个末影水晶复活末影龙」
     * 也会以这座新传送门为中心。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean exitPortal = false;

    /**
     * 替换投影容器填充物：允许用 <code>/fca replace</code> 改掉投影（Litematica）里容器中的填充物。
     *
     * <p>投影的方块实体数据只存在于客户端，所以真正干活的是生存助手（fdevo-survival-assistant）；
     * 这条规则的作用是总开关——关着的时候客户端那条命令直接拒绝执行，开着才动手。</p>
     *
     * <p>用法（客户端输入）：</p>
     * <ol>
     *   <li><code>/fca replace</code>：副手物品当「被替换物」，主手物品当「替换物」；</li>
     *   <li><code>/fca replace &lt;被替换物&gt; &lt;替换物&gt;</code>：直接写物品 id；</li>
     *   <li><code>/fca replace grab</code>：把投影容器里最常见的那种填充物直接拿到副手（免去自己找实物）；</li>
     *   <li><code>/fca replace grab &lt;物品 id&gt;</code>：把投影容器里指定物品拿到副手。</li>
     * </ol>
     *
     * <p>改之前会先给 <code>.litematic</code> 留一份 <code>.bak</code> 备份。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean replaceFiller = false;

    /**
     * 替换投影容器填充物：要动哪几类容器。默认 {@code all}（投影里所有带物品的容器）。
     *
     * <p>可选值：{@code all}、{@code hopper}、{@code chest}、{@code shulker_box}、{@code crafter}、
     * {@code dropper}、{@code dispenser}；也可以写逗号组合，例如 {@code hopper,chest}。</p>
     *
     * <p>判定用的是区块实体自带的 {@code id}（{@code minecraft:hopper} 这种），
     * 所以染色潜影盒也归到 {@code shulker_box} 一类；{@code chest} 同时包含陷阱箱。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE},
            options = {"all", "hopper", "chest", "shulker_box", "crafter", "dropper", "dispenser"},
            strict = false
    )
    public static String replaceFillerTypes = "all";

    /**
     * 游商无限交易：游商的交易永远不会「用光」，可以一直换。
     *
     * <p>原版每成交一次就把这一条的 {@code uses} 加一，加到 {@code maxUses} 就锁住不再可换。
     * 规则开着时直接跳过那次自增，所以 uses 一直是 0，锁不上。</p>
     *
     * <p>只作用于游商：村民的交易刷新（补货）逻辑保持原版。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean infiniteTraderTrades = false;

    /**
     * 不会消失的游商：用命名牌（或任何方式）给游商起名字之后，它就不再倒计时消失了。
     *
     * <p>同时把刷新收成「一个世界同时只有一只」：原版刷新器并不检查世界里有没有游商，
     * 一旦有一只永不消失的，之后的刷新还会继续叠。规则开着时，维度里已经有活着的游商就不刷，
     * 没有时才按原版倒计时与概率刷一只新的。</p>
     *
     * <p>没起名字的游商照旧会到点消失，免得世界被游商占满。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean persistentNamedTrader = false;

    /**
     * 更好的放置流体：副手「冰」+ 主手「水桶」放水、副手「岩浆块」+ 主手「岩浆桶」放岩浆时，
     * 桶不消耗，改成消耗副手的冰 / 岩浆块各一个。
     *
     * <p>先让原版放完（射线、能否放置、音效都走原版），再把主手换回原来的桶、副手扣一个。
     * 创造模式不扣副手；放置失败时什么都不会扣。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean betterFluidPlacement = false;

    /**
     * 更好的去皮与雕刻：副手拿斧头、主手原木右键「放下」，放下的一瞬间变成去皮原木；
     * 副手拿剪刀、主手南瓜右键放下，变成雕刻南瓜（朝向按玩家朝向）。
     *
     * <p>只在放下成功之后替换方块，所以放置面、能否放置、音效全部照原版。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean betterStripping = false;

    /**
     * 扫地机：每隔一段时间把地上的掉落物清掉一批。
     *
     * <p>清理逻辑不在 Java 里，全部由 {@code sweeper_dp} 数据包实现（倒计时血条、聊天提示、
     * 抬头下蹲开菜单、每个玩家的静音标签、矿车/船白名单）。打开这条规则 = 把 jar 里带的那份数据包
     * 写进 {@code <世界>/datapacks/fca_sweeper/} 并挂上去；关掉 = 先停函数再删包，保证真的不跑。</p>
     */
    @Rule(
            categories = {FDEVO, RuleCategory.FEATURE}
    )
    public static boolean fdevoSweeper = false;
}
