package com.fdevo.carpetaddition.client;

import com.fdevo.carpetaddition.helpers.rule.replaceFiller.ReplaceFillerPayload;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 客户端那一半：<code>/fsa replace</code>（不叫 /fca，见 {@link #buildTree()} 里的说明）。
 *
 * <p>为什么替换只能在客户端做：投影（Litematica）的方块实体数据只活在客户端内存和
 * {@code .litematic} 文件里，服务端没有份。服务端那边（{@code ReplaceFillerPayload}）
 * 把「规则开没开」和「只动哪几类容器」推过来，命令本身在这里注册与执行。</p>
 *
 * <p>命令形态：</p>
 * <ul>
 *   <li>{@code /fsa replace} —— 副手当被替换物、主手当替换物；</li>
 *   <li>{@code /fsa replace grab} —— 直接把投影容器里最常见的那种填充物选成被替换物（不消耗实物）；</li>
 *   <li>{@code /fsa replace grab <物品 id>} —— 指定投影容器里的某个物品；</li>
 *   <li>{@code /fsa replace <被替换物> <替换物>} —— 两个 id 都手写。</li>
 * </ul>
 */
public class ReplaceFillerClient implements ClientModInitializer {

    /** 服务端推过来的规则开关；默认关。 */
    private static volatile boolean ruleEnabled = false;

    /** 服务端推过来的容器类型过滤（{@code all} 或逗号组合）。 */
    private static volatile String ruleTypes = "all";

    /** {@code /fsa replace grab} 选中的「被替换物」，不用真拿在手上。 */
    private static String pendingFrom = null;

    /** 规则开没开（服务端推过来的）。 */
    public static boolean isRuleEnabled() {
        return ruleEnabled;
    }

    /** 当前选中的「被替换物」id，没有就 null。 */
    public static String pendingFrom() {
        return pendingFrom;
    }

    /** 由投影容器界面左键点击时调用：把某一格里的物品记成「被替换物」。 */
    public static void setPendingFrom(String id) {
        pendingFrom = id;
    }

    @Override
    public void onInitializeClient() {
        // 载荷注册在 mod 主初始化里（ReplaceFillerPayload.register() 是幂等的），
        // 这里再 register 一次会抛「Packet type ... is already registered!」直接把游戏崩掉。
        ReplaceFillerPayload.register();
        ClientPlayNetworking.registerGlobalReceiver(ReplaceFillerPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    ruleEnabled = payload.enabled();
                    ruleTypes = payload.types() == null || payload.types().isBlank() ? "all" : payload.types();
                }));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                dispatcher.register(buildTree()));

        // 让 FAF 之类的联动模组能在日志里确认「投影容器」入口是活的
        com.fdevo.carpetaddition.FdevoCarpetAddition.LOGGER.info(
                "[fca] client ready: projection container api = /fsa replace + FcaProjectionApi.openTargetedContainer()");
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> buildTree() {
        boolean hasLitematica = FabricLoader.getInstance().isModLoaded("litematica");

        // 根字面量刻意<b>不</b>叫 "fca"：客户端命令会并进客户端自己的命令表，而原版
        // ClientPacketListener#sendCommand 会先拿客户端命令表解析整条命令，解析失败就直接报
        // 「错误的命令参数」并且不发给服务端 —— 一旦客户端上有 /fca 节点，服务端 /fca 的规则参数
        // 就全被挡住（表现为 /fca <规则> <值> 全部报错、分类按钮点了也报错）。
        LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("fsa");
        if (!hasLitematica) {
            root.then(ClientCommands.literal("replace").executes(context -> {
                context.getSource().sendError(Component.literal("[fca] 没有装投影（Litematica），这条命令用不了"));
                return 0;
            }));
            return root;
        }

        LiteralArgumentBuilder<FabricClientCommandSource> replace = ClientCommands.literal("replace")
                .executes(context -> runReplace(context.getSource(), null, null));

        replace.then(ClientCommands.literal("grab")
                .executes(context -> runGrab(context.getSource(), null))
                .then(ClientCommands.argument("item", StringArgumentType.word())
                        .executes(context -> runGrab(context.getSource(),
                                StringArgumentType.getString(context, "item")))));

        replace.then(ClientCommands.argument("from", StringArgumentType.word())
                .then(ClientCommands.argument("to", StringArgumentType.word())
                        .executes(context -> runReplace(context.getSource(),
                                StringArgumentType.getString(context, "from"),
                                StringArgumentType.getString(context, "to")))));

        root.then(replace);
        return root;
    }

    private static int runGrab(FabricClientCommandSource source, String wantedId) {
        if (!ruleEnabled) {
            source.sendError(Component.literal("[fca] 规则没开：先 /fca replaceFiller true"));
            return 0;
        }
        List<SchematicFillers.Filler> fillers = SchematicFillers.histogram(ruleTypes);
        if (fillers.isEmpty()) {
            source.sendError(Component.literal("[fca] 当前加载的投影里没找到带物品的容器（类型过滤：" + ruleTypes + "）"));
            return 0;
        }
        SchematicFillers.Filler picked;
        if (wantedId == null) {
            picked = fillers.get(0);
        } else {
            String normalized = SchematicFillers.normalize(wantedId);
            picked = fillers.stream().filter(filler -> filler.id().equals(normalized)).findFirst().orElse(null);
            if (picked == null) {
                source.sendError(Component.literal("[fca] 投影容器里没有 " + normalized + "，可用 /fsa replace grab 看最常见的那个"));
                return 0;
            }
        }
        pendingFrom = picked.id();
        source.sendFeedback(Component.literal("[fca] 已选好被替换物：" + picked.id()
                + "（投影里共 " + picked.total() + " 个）。主手拿着替换物，再输入 /fsa replace"));
        return 1;
    }

    private static int runReplace(FabricClientCommandSource source, String fromArg, String toArg) {
        if (!ruleEnabled) {
            source.sendError(Component.literal("[fca] 规则没开：先 /fca replaceFiller true"));
            return 0;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            source.sendError(Component.literal("[fca] 玩家还没进世界"));
            return 0;
        }

        String to = toArg != null ? SchematicFillers.normalize(toArg)
                : SchematicFillers.idOf(minecraft.player.getMainHandItem());
        if (to == null) {
            source.sendError(Component.literal("[fca] 主手是空的：拿一件替换物，或者写 /fsa replace <被替换物> <替换物>"));
            return 0;
        }
        if (SchematicFillers.stackOf(to).isEmpty()) {
            source.sendError(Component.literal("[fca] 不认识这个替换物 id：" + to));
            return 0;
        }

        String from = fromArg != null ? SchematicFillers.normalize(fromArg) : pendingFrom;
        if (from == null) {
            ItemStack offhand = minecraft.player.getOffhandItem();
            from = SchematicFillers.idOf(offhand);
        }
        if (from == null) {
            source.sendError(Component.literal("[fca] 副手是空的：拿一件被替换物，或用 /fsa replace grab 从投影里选"));
            return 0;
        }
        if (from.equals(to)) {
            source.sendError(Component.literal("[fca] 被替换物和替换物是同一个物品：" + from));
            return 0;
        }

        SchematicFillers.Result result = SchematicFillers.replace(from, to, ruleTypes);
        if (result.replaced() == 0) {
            source.sendError(Component.literal("[fca] 没找到可替换的 " + from
                    + "（类型过滤：" + ruleTypes + "，检查过的容器：" + result.containers() + " 个）"));
            return 0;
        }
        StringBuilder message = new StringBuilder("[fca] 把 ").append(result.replaced())
                .append(" 个 ").append(from).append(" 换成了 ").append(to)
                .append("，涉及 ").append(result.placements()).append(" 个投影、")
                .append(result.containers()).append(" 个容器（类型过滤：").append(ruleTypes).append("）");
        if (!result.files().isEmpty()) {
            message.append("；已写回 ").append(String.join("、", result.files()))
                    .append("（原文件备份为 .bak）");
        }
        source.sendFeedback(Component.literal(message.toString()));
        pendingFrom = null;
        return 1;
    }
}
