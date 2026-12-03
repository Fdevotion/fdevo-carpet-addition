package com.fdevo.carpetaddition;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import carpet.api.settings.CarpetRule;
import carpet.api.settings.InvalidRuleValueException;
import carpet.api.settings.RuleHelper;
import carpet.api.settings.SettingsManager;
import carpet.utils.Translations;
import com.fdevo.carpetaddition.helpers.ConfigPrune;
import com.fdevo.carpetaddition.helpers.FcaConfMigration;
import com.fdevo.carpetaddition.helpers.FcaRulePersistence;
import com.fdevo.carpetaddition.helpers.SettingsMigration;
import com.fdevo.carpetaddition.helpers.rule.barrierRecipe.BarrierRecipe;
import com.fdevo.carpetaddition.helpers.rule.dyedTerracotta.DyedTerracottaRecipes;
import com.fdevo.carpetaddition.helpers.rule.lightBlockRecipe.LightBlockRecipe;
import com.fdevo.carpetaddition.helpers.rule.endPortalFrameRecipe.EndPortalFrameRecipe;
import com.fdevo.carpetaddition.helpers.rule.infiniteBeacon.InfiniteBeaconHelper;
import com.fdevo.carpetaddition.helpers.rule.chunkTicketView.ChunkTicketViewHelper;
import com.fdevo.carpetaddition.helpers.rule.observerZone.ObserverZoneHelper;
import com.fdevo.carpetaddition.helpers.rule.replaceFiller.ReplaceFillerSettings;
import com.fdevo.carpetaddition.helpers.rule.sweeper.SweeperHelper;
import com.fdevo.carpetaddition.helpers.rule.sweeper.SweeperPack;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.Permissions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Carpet 扩展本体。
 *
 * <p>{@code SettingsManager} 的 identifier 一次性决定三件事，改之前想清楚：
 * <ul>
 *   <li>游戏内命令名（这里是 {@code /fca}）</li>
 *   <li>配置文件：{@code <world>/fca.conf}</li>
 *   <li>翻译键前缀：{@code carpet.rule.<rule>.name|desc}、{@code carpet.category.<CATEGORY>}</li>
 * </ul>
 */
public class FdevoCarpetExtension implements CarpetExtension {

    // identifier 直接当命令名用，所以取短名 /fca。
    // 不能叫 "fdevo"：fdevo-survival-assistant 已经注册了 /fdevo 命令，撞名会让 Carpet 打印
    // "Failed to add settings command for fdevo. It is masking previous command." 并使规则命令失效。
    public static final String IDENTIFIER = "fca";
    public static final String FANCY_NAME = "Fdevo Carpet Addition";

    @Override
    public void onGameStarted() {
        // 规则只注册进 Carpet 的**主**管理器。
        //
        // 以前是「扩展自己的 manager + 再镜像一份进主 manager」，好处是 /fca 由 Carpet 自动生成，
        // 坏处是所有按「管理器 + 规则名」建表的界面（carpet-dds 那套规则管理器）会把 28 条规则
        // 算成 56 条：一套中文（来自 fca 的翻译键）、一套原始名（主管理器用 carpet 前缀查不到）。
        //
        // 现在只留主管理器：/carpet 分类表里有 [FCA]、DDS 里只有一套；/fca 改成本类自己注册的
        // 别名命令，历史 fca.conf 由 FcaConfMigration 搬进 carpet.conf（Carpet 会自动读写它）。
        SettingsManager main = CarpetServer.settingsManager;
        if (main == null) {
            FdevoCarpetAddition.LOGGER.error(
                    "[fca] Carpet's main settings manager is null; rules are unavailable this run");
            return;
        }
        main.parseSettingsClass(FdevoSettings.class);
        main.registerRuleObserver(this::onRuleChanged);
    }

    /** 规则现在住在 Carpet 的主管理器里；这里集中取一次，免得每处都写 CarpetServer.xxx。 */
    private static SettingsManager rules() {
        return CarpetServer.settingsManager;
    }

    @Override
    public SettingsManager extensionSettingsManager() {
        // 故意返回 null：Carpet 就不会给本扩展单独建 manager、不会读写 <world>/fca.conf，
        // 也不会注册 /fca（那个命令由 registerCommands 自己挂）。
        return null;
    }

    /** 规则被 {@code /fca <rule> <value>} 改动后的回调：把需要「立即生效」的规则同步到原版。 */
    private void onRuleChanged(CommandSourceStack source, CarpetRule<?> rule, String newValue) {
        switch (rule.name()) {
            // 配方是数据包：开关一变就建/删数据包并让原版重载，配方书与 JEI 才会同步。
            case "dyedTerracotta" -> DyedTerracottaRecipes.sync(source.getServer());
            case "endPortalFrameRecipe" -> EndPortalFrameRecipe.sync(source.getServer());
            case "barrierRecipe" -> BarrierRecipe.sync(source.getServer());
            case "lightBlockRecipe" -> LightBlockRecipe.sync(source.getServer());
            case "infiniteBeacon" -> {
                if (FdevoSettings.infiniteBeacon) {
                    InfiniteBeaconHelper.applyAll(source.getServer());
                } else {
                    InfiniteBeaconHelper.clearAll(source.getServer());
                }
            }
            // 开关一变就把区域里的侦测器叫醒/重新冻住，否则它们会卡在上一轮的状态里。
            case "observerZone" -> ObserverZoneHelper.onRuleChanged(source.getServer());
            // 区块加载范围的开关：打开立刻推一份，关掉推空包让客户端把框擦掉。
            case "chunkTicketView" -> ChunkTicketViewHelper.onRuleChanged(source.getServer());
            // 替换投影容器填充物：真正的替换在客户端，这里只把开关与容器类型推过去。
            case "replaceFiller", "replaceFillerTypes" -> ReplaceFillerSettings.onRuleChanged(source.getServer());
            // 扫地机：规则开关 = 挂/卸载世界数据包 fca_sweeper。
            case "fdevoSweeper" -> SweeperHelper.onRuleChanged(source.getServer(), rule.name());
            default -> {
            }
        }
    }

    @Override
    public void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher,
                                 CommandBuildContext buildContext) {
        // 规则住在 Carpet 主管理器里（extensionSettingsManager() 返回 null），所以 /fca 这套命令
        // 完全由这里注册：
        //   /fca                        —— 帮助（版本 + 分类入口 + 已改过的规则）
        //   /fca <规则>                 —— 看某条规则（中文名/说明/当前值/默认值/可选值）
        //   /fca <规则> <值>            —— 改规则（和 /carpet <规则> <值> 等价）
        //   /fca cl / /fca zone clear   —— 清除侦测器选区
        //   /fca sweeper ...            —— 扫地机快捷入口
        //   /fca feature|survival|fdevo —— 分类浏览（大小写都注册，Carpet 的按钮会把分类名原样发过来）
        dispatcher.register(Commands.literal(IDENTIFIER)
                .executes(context -> printHelp(context.getSource()))
                .then(Commands.literal("cl")
                        .requires(source -> source.permissions()
                                .hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(context -> clearObserverZone(context.getSource())))
                .then(Commands.literal("zone")
                        .then(Commands.literal("clear")
                                .requires(source -> source.permissions()
                                        .hasPermission(Permissions.COMMANDS_GAMEMASTER))
                                .executes(context -> clearObserverZone(context.getSource()))))
                .then(sweeperNode())
                .then(categoryNode("feature"))
                .then(categoryNode("Feature"))
                .then(categoryNode("survival"))
                .then(categoryNode("Survival"))
                .then(categoryNode("fdevo"))
                .then(categoryNode("Fdevo"))
                .then(setDefaultNode())
                .then(Commands.argument("rule", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(ruleNames(), builder))
                        .executes(context -> showRule(context.getSource(),
                                StringArgumentType.getString(context, "rule")))
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                .requires(FdevoCarpetExtension::isAdmin)
                                .executes(context -> setRuleValue(context.getSource(),
                                        StringArgumentType.getString(context, "rule"),
                                        StringArgumentType.getString(context, "value"))))));
    }

    /**
     * {@code /fca setDefault <规则> <值>}：改值 + 写进世界 {@code carpet.conf} + 写进
     * {@code config/carpet/default_carpet.conf}。
     *
     * <p>两者都写的原因：世界配置只管当前世界；默认配置管「没有自己 carpet.conf 的世界」。
     * Carpet 自带的 {@code /carpet setDefault} 在 26.3 里只落世界配置，新世界照样回到默认值，
     * 所以这里补一个语义完整的入口。</p>
     */
    private LiteralArgumentBuilder<CommandSourceStack> setDefaultNode() {
        return Commands.literal("setDefault")
                .requires(FdevoCarpetExtension::isAdmin)
                .then(Commands.argument("rule", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(ruleNames(), builder))
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                .executes(context -> setRuleAsDefault(context.getSource(),
                                        StringArgumentType.getString(context, "rule"),
                                        StringArgumentType.getString(context, "value")))));
    }

    /** 所有规则名，用于补全。 */
    private static List<String> ruleNames() {
        List<String> names = new ArrayList<>();
        for (CarpetRule<?> rule : rules().getCarpetRules()) {
            names.add(rule.name());
        }
        names.sort(String::compareTo);
        return names;
    }

    /** {@code /fca}：版本、分类入口、以及当前不是默认值的规则。 */
    private int printHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(FANCY_NAME + " version: " + version()), false);
        source.sendSuccess(() -> Component.literal("Browse categories:"), false);
        source.sendSuccess(() -> Component.literal("[Feature] [Survival] [FCA]"), false);

        List<CarpetRule<?>> changed = new ArrayList<>();
        for (CarpetRule<?> rule : rules().getCarpetRules()) {
            if (!RuleHelper.isInDefaultValue(rule)) {
                changed.add(rule);
            }
        }
        if (changed.isEmpty()) {
            source.sendSuccess(() -> Component.literal("All rules are at their default values."), false);
            return 1;
        }
        changed.sort(Comparator.comparing(CarpetRule::name));
        source.sendSuccess(() -> Component.literal("Current settings:"), false);
        for (CarpetRule<?> rule : changed) {
            source.sendSuccess(() -> Component.literal(" - " + rule.name() + " = " + RuleHelper.toRuleString(rule.value())), false);
        }
        return changed.size();
    }

    /** {@code /fca <规则>}：一条规则的完整信息。 */
    private int showRule(CommandSourceStack source, String ruleName) {
        CarpetRule<?> rule = rules().getCarpetRule(ruleName);
        if (rule == null) {
            source.sendFailure(Component.literal("[fca] 不存在规则 " + ruleName));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(RuleHelper.translatedName(rule)), false);
        source.sendSuccess(() -> Component.literal(RuleHelper.translatedDescription(rule)), false);
        source.sendSuccess(() -> Component.literal("Tags: " + rule.categories()), false);
        String suffix = RuleHelper.isInDefaultValue(rule) ? " (default value)" : " (modified value)";
        source.sendSuccess(() -> Component.literal("current value: "
                + RuleHelper.toRuleString(rule.value()) + suffix), false);
        if (!rule.suggestions().isEmpty()) {
            source.sendSuccess(() -> Component.literal("Options: " + rule.suggestions()), false);
        }
        return 1;
    }

    /** {@code /fca <规则> <值>}：改值，并立刻写进当前世界的 carpet.conf。 */
    private int setRuleValue(CommandSourceStack source, String ruleName, String value) {
        CarpetRule<?> rule = rules().getCarpetRule(ruleName);
        if (rule == null) {
            source.sendFailure(Component.literal("[fca] 不存在规则 " + ruleName));
            return 0;
        }
        try {
            rule.set(source, value);
        } catch (InvalidRuleValueException e) {
            source.sendFailure(Component.literal("[fca] 设置 " + ruleName + " 失败：" + e.getMessage()));
            return 0;
        }
        String shown = RuleHelper.toRuleString(rule.value());
        source.sendSuccess(() -> Component.literal(rule.name() + ": " + shown), false);
        // 顺手落盘：/carpet 的 setDefault 各版本行为不一致，这里语义固定 —— 写世界 carpet.conf，
        // 重进世界/重启服务器都保留；新世界要默认值请用 /fca setDefault。
        boolean saved = FcaRulePersistence.persistWorld(source.getServer(), ruleName, shown);
        source.sendSuccess(() -> Component.translatable(saved
                ? "fca.command.saved_hint"
                : "fca.command.save_failed", rule.name(), shown), false);
        return 1;
    }

    /** {@code /fca setDefault <规则> <值>}：改值 + 写世界配置 + 写全局默认配置。 */
    private int setRuleAsDefault(CommandSourceStack source, String ruleName, String value) {
        CarpetRule<?> rule = rules().getCarpetRule(ruleName);
        if (rule == null) {
            source.sendFailure(Component.literal("[fca] 不存在规则 " + ruleName));
            return 0;
        }
        try {
            rule.set(source, value);
        } catch (InvalidRuleValueException e) {
            source.sendFailure(Component.literal("[fca] 设置 " + ruleName + " 失败：" + e.getMessage()));
            return 0;
        }
        String shown = RuleHelper.toRuleString(rule.value());
        boolean world = FcaRulePersistence.persistWorld(source.getServer(), ruleName, shown);
        boolean global = FcaRulePersistence.persistDefault(ruleName, shown);
        source.sendSuccess(() -> Component.literal(rule.name() + ": " + shown), false);
        if (world && global) {
            source.sendSuccess(() -> Component.translatable("fca.command.default_saved", rule.name(), shown), false);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable("fca.command.save_failed", rule.name(), shown), false);
        return 0;
    }

    /** 分类浏览节点：Carpet 的按钮会把分类名原样当参数发过来，所以大小写都注册一份。 */
    private LiteralArgumentBuilder<CommandSourceStack> categoryNode(String literal) {
        return Commands.literal(literal)
                .executes(context -> listCategory(context.getSource(), literal.toLowerCase(java.util.Locale.ROOT)));
    }

    /**
     * 列出某个分类下的规则：中文名 + 内部名 + 当前值。
     *
     * <p>规则现在属于 {@code carpet} 管理器，翻译键走 {@code carpet.rule.<规则>.name}；
     * 中文名字体由 {@link RuleHelper#translatedName(CarpetRule)} 统一取，避免我们自己拼键名。</p>
     */
    /**
     * 判断一条规则是不是本模组声明的（每个 {@code FdevoSettings} 字段都带 {@code FDEVO} 分类）。
     *
     * <p>规则并入 Carpet 主管理器后，{@code getCarpetRules()} 里混着原版 carpet 的上百条规则，
     * 只能靠分类标记把自己人挑出来。</p>
     */
    private static boolean isOwnRule(CarpetRule<?> rule) {
        for (String name : rule.categories()) {
            if (name.equalsIgnoreCase("fdevo")) {
                return true;
            }
        }
        return false;
    }

    private int listCategory(CommandSourceStack source, String category) {
        List<CarpetRule<?>> rules = new ArrayList<>();
        for (CarpetRule<?> rule : rules().getCarpetRules()) {
            // 规则已经并入 Carpet 主管理器，这个命令只列「我们自己的」规则，
            // 否则 /fca Feature 会把原版 carpet 的 feature 规则也一起倒出来。
            if (!isOwnRule(rule)) {
                continue;
            }
            for (String name : rule.categories()) {
                if (name.equalsIgnoreCase(category)) {
                    rules.add(rule);
                    break;
                }
            }
        }
        if (rules.isEmpty()) {
            source.sendFailure(Component.literal("[fca] 没有分类 " + category + " 的规则"));
            return 0;
        }
        rules.sort(Comparator.comparing(CarpetRule::name));

        Component header = Component.translatable("carpet.category." + category)
                .append(Component.literal(" (" + rules.size() + ")"));
        source.sendSuccess(() -> header, false);
        for (CarpetRule<?> rule : rules) {
            String line = " - " + RuleHelper.translatedName(rule) + " = " + RuleHelper.toRuleString(rule.value());
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return rules.size();
    }

    /** {@code /fca cl} 与 {@code /fca zone clear} 共用的执行体。 */
    private static int clearObserverZone(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        int woken = ObserverZoneHelper.clear(server);
        source.sendSuccess(() -> Component.translatable("fca.zone.cleared", woken), false);
        return 1;
    }

    // ------------------------------------------------------------------
    // 扫地机：/fca sweeper ...
    // ------------------------------------------------------------------

    private LiteralArgumentBuilder<CommandSourceStack> sweeperNode() {
        return Commands.literal("sweeper")
                .executes(context -> sweeperStatus(context.getSource()))
                .then(Commands.literal("status").executes(context -> sweeperStatus(context.getSource())))
                .then(Commands.literal("on")
                        .requires(FdevoCarpetExtension::isAdmin)
                        .executes(context -> sweeperOn(context.getSource())))
                .then(Commands.literal("off")
                        .requires(FdevoCarpetExtension::isAdmin)
                        .executes(context -> setRule(context.getSource(), "fdevoSweeper", "false")))
                .then(Commands.literal("now")
                        .requires(FdevoCarpetExtension::isAdmin)
                        .executes(context -> sweepNow(context.getSource())));
    }

    private static boolean isAdmin(CommandSourceStack source) {
        return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /**
     * {@code /fca sweeper on}：打开规则，并且**立刻启动**扫地机。
     *
     * <p>规则本来就开着的时候 {@code rule.set} 不会触发「规则变了」的回调，所以这里要自己补一次
     * {@link SweeperPack#syncAndStart}，否则玩家敲了 {@code on} 却什么都不发生（世界载入时是待机状态）。</p>
     */
    private int sweeperOn(CommandSourceStack source) {
        boolean wasOn = FdevoSettings.fdevoSweeper;
        if (setRule(source, "fdevoSweeper", "true") == 0) {
            return 0;
        }
        if (wasOn) {
            // 刚才值没变，回调没跑；这里补上「装包 + 启动」。
            SweeperPack.syncAndStart(source.getServer());
        }
        return 1;
    }

    private int setRule(CommandSourceStack source, String ruleName, String value) {
        CarpetRule<?> rule = rules().getCarpetRule(ruleName);
        if (rule == null) {
            source.sendFailure(Component.literal("[fca] 不存在规则 " + ruleName));
            return 0;
        }
        try {
            rule.set(source, value);
        } catch (InvalidRuleValueException e) {
            source.sendFailure(Component.literal("[fca] 设置 " + ruleName + " 失败：" + e.getMessage()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("fca.sweeper.rule_set", ruleName, String.valueOf(rule.value())), false);
        FcaRulePersistence.persistWorld(source.getServer(), ruleName, RuleHelper.toRuleString(rule.value()));
        return 1;
    }

    private int sweepNow(CommandSourceStack source) {
        boolean ran = SweeperHelper.sweepNow(source.getServer());
        if (!ran) {
            source.sendFailure(Component.translatable("fca.sweeper.not_installed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("fca.sweeper.now"), false);
        return 1;
    }

    private int sweeperStatus(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        source.sendSuccess(() -> Component.translatable("fca.sweeper.status",
                Component.translatable(FdevoSettings.fdevoSweeper ? "fca.sweeper.state.on" : "fca.sweeper.state.off"),
                Component.translatable(SweeperHelper.isInstalled(server)
                        ? "fca.sweeper.pack.installed" : "fca.sweeper.pack.missing")), false);
        return 1;
    }

    @Override
    public void onServerLoaded(MinecraftServer server) {
        // 注意顺序：Carpet 的 onServerLoaded 先对每个 manager 调 attachServer（此时 fca.conf 已读），
        // 再回调扩展的 onServerLoaded，所以迁移只能在这里做，做完必须手动把值应用一遍，
        // 否则这一轮启动会退回默认值，要等下次重启才生效。
        Map<String, String> migrated = SettingsMigration.migrate(server);
        applyMigrated(server, migrated);
        // 迁移之后再清：否则刚改名的合法键会被当成「本 manager 认不出」而删掉。
        ConfigPrune.pruneUnknown(server, rules());
        // 规则搬进 Carpet 主管理器之后，历史 fca.conf 里的值要搬进 carpet.conf，否则老存档升级后
        // 所有规则会静默回到默认值。搬完把 fca.conf 改名成 fca.conf.migrated，避免下次重复搬。
        FcaConfMigration.migrate(server, rules());
    }

    private void applyMigrated(MinecraftServer server, Map<String, String> migrated) {
        if (migrated.isEmpty()) {
            return;
        }
        CommandSourceStack source = server.createCommandSourceStack();
        for (Map.Entry<String, String> entry : migrated.entrySet()) {
            CarpetRule<?> rule = rules().getCarpetRule(entry.getKey());
            if (rule == null) {
                FdevoCarpetAddition.LOGGER.warn(
                        "[fca] cannot migrate unknown rule '{}'", entry.getKey());
                continue;
            }
            try {
                rule.set(source, entry.getValue());
            } catch (InvalidRuleValueException e) {
                FdevoCarpetAddition.LOGGER.warn(
                        "[fca] cannot migrate rule '{}' to value '{}': {}",
                        entry.getKey(), entry.getValue(), e.getMessage());
            }
        }
    }

    @Override
    public String version() {
        return FdevoCarpetAddition.version();
    }

    @Override
    public Map<String, String> canHasTranslations(String lang) {
        return Translations.getTranslationFromResourcePath(
                "assets/" + FdevoCarpetAddition.MOD_ID + "/lang/" + lang + ".json");
    }
}
