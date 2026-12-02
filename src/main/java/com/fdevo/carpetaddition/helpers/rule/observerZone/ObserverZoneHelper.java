package com.fdevo.carpetaddition.helpers.rule.observerZone;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 局部禁用侦测器：拿「选区工具」（默认木镐）左键点第一个角、右键点第二个角，
 * 这两个角围成的立方体里，侦测器不再 tick、不再响应邻居变化、也不再输出红石信号。
 *
 * <p>为什么必须拦下左键：选区工具就是普通物品，左键本来会挖掉方块。命中工具时返回
 * {@link InteractionResult#FAIL}，Fabric 会取消这次挖掘，方块原样留着。</p>
 *
 * <p>区域只有一个，再选一次就覆盖（和 {@code /fca} 规则一样，不做命名多区域）。
 * 选点状态存在内存里，不落盘——重启后区域还在，但「点了一半的选区」没了，重选即可。</p>
 */
public final class ObserverZoneHelper {

    private static final Map<UUID, BlockPos> POS1 = new HashMap<>();
    private static final Map<UUID, BlockPos> POS2 = new HashMap<>();

    /** 刷新时最多遍历这么多方块；再大的区域就不主动唤醒侦测器了。 */
    private static final long REFRESH_LIMIT = 262_144L;

    private ObserverZoneHelper() {
    }

    public static void register() {
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
                return InteractionResult.PASS;
            }
            if (hand != InteractionHand.MAIN_HAND || !canSelect(serverPlayer)) {
                return InteractionResult.PASS;
            }
            pick(serverPlayer, serverLevel, pos, true);
            // 别把方块挖了：选区工具不是真的拿来挖的。
            return InteractionResult.FAIL;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
                return InteractionResult.PASS;
            }
            if (hand != InteractionHand.MAIN_HAND || !canSelect(serverPlayer)) {
                return InteractionResult.PASS;
            }
            pick(serverPlayer, serverLevel, hitResult.getBlockPos(), false);
            // 吞掉这次交互，避免拿工具点到箱子/工作台之类把界面打开。
            return InteractionResult.SUCCESS;
        });

        ServerLifecycleEvents.SERVER_STARTED.register(ObserverZoneHelper::onServerStarted);
    }

    /** 服务器起来时把存档里的区域读进内存（mixin 只读内存）。 */
    private static void onServerStarted(MinecraftServer server) {
        ObserverZoneRegion saved = ObserverZoneData.get(server).region();
        ObserverZoneState.setRegion(saved);
        if (saved != null) {
            FdevoCarpetAddition.LOGGER.info(
                    "[fca] observer zone loaded: {} ({} blocks)", saved.encode(), saved.volume());
        }
    }

    /** 规则开关变化时调用：关掉要把区域里的侦测器叫醒，同时让客户端把框擦掉。 */
    public static void onRuleChanged(MinecraftServer server) {
        if (server == null) {
            return;
        }
        ObserverZonePayload.broadcast(server);
        ObserverZoneRegion region = ObserverZoneState.region();
        if (region == null) {
            return;
        }
        ServerLevel level = server.getLevel(region.dimension());
        if (level == null || region.volume() > REFRESH_LIMIT) {
            return;
        }
        int woken = refreshObservers(level, region);
        FdevoCarpetAddition.LOGGER.info(
                "[fca] observer zone {} ({} observers nudged)",
                FdevoSettings.observerZone ? "enabled" : "disabled", woken);
    }

    private static boolean canSelect(ServerPlayer player) {
        if (!FdevoSettings.observerZone) {
            return false;
        }
        if (!player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return false;
        }
        return isWand(player.getMainHandItem());
    }

    private static boolean isWand(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        String configured = FdevoSettings.observerZoneWand;
        if (configured == null || configured.isBlank()) {
            return false;
        }
        Identifier wanted = Identifier.tryParse(configured.trim());
        if (wanted == null) {
            wanted = Identifier.withDefaultNamespace(configured.trim());
        }
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(wanted);
    }

    private static void pick(ServerPlayer player, ServerLevel level, BlockPos pos, boolean first) {
        UUID id = player.getUUID();
        (first ? POS1 : POS2).put(id, pos.immutable());
        BlockPos a = POS1.get(id);
        BlockPos b = POS2.get(id);
        if (a == null || b == null) {
            player.sendSystemMessage(Component.translatable(
                    first ? "fca.zone.pos1" : "fca.zone.pos2",
                    pos.getX(), pos.getY(), pos.getZ()));
            return;
        }
        ObserverZoneRegion region = ObserverZoneRegion.fromCorners(level.dimension(), a, b);
        ObserverZoneRegion previous = ObserverZoneState.region();
        MinecraftServer server = level.getServer();
        apply(server, region);
        // 旧区域里被冻住的侦测器要叫醒，否则它们会一直保持静默。
        if (previous != null && !previous.equals(region) && server != null) {
            ServerLevel previousLevel = server.getLevel(previous.dimension());
            if (previousLevel != null && previous.volume() <= REFRESH_LIMIT) {
                refreshObservers(previousLevel, previous);
            }
        }
        player.sendSystemMessage(Component.translatable(
                "fca.zone.set",
                region.min().getX(), region.min().getY(), region.min().getZ(),
                region.max().getX(), region.max().getY(), region.max().getZ(),
                region.volume()));
    }

    /** 写入内存 + 存档，推给客户端，并打一条日志。 */
    public static void apply(MinecraftServer server, ObserverZoneRegion region) {
        ObserverZoneState.setRegion(region);
        if (server != null) {
            ObserverZoneData.get(server).setRegion(region);
        }
        ObserverZonePayload.broadcast(server);
        FdevoCarpetAddition.LOGGER.info(
                "[fca] observer zone set: {} ({} blocks)", region.encode(), region.volume());
    }

    /**
     * 清掉当前选区（{@code /fca zone clear}）。
     *
     * <p>顺序和 {@link #apply} 相反：先把内存与存档里的区域置空、再广播空载荷（客户端把框擦掉），
     * 最后把旧区域里的侦测器叫醒——它们被冻住时是「不 tick」的状态，区域没了必须重新排一次 tick
     * 才会恢复响应。</p>
     *
     * @return 被叫醒的侦测器数量；区域太大（超过 {@link #REFRESH_LIMIT}）时不主动唤醒，返回 0
     */
    public static int clear(MinecraftServer server) {
        ObserverZoneRegion previous = ObserverZoneState.region();
        ObserverZoneState.clear();
        if (server != null) {
            ObserverZoneData.get(server).setRegion(null);
        }
        ObserverZonePayload.broadcast(server);

        int woken = 0;
        if (previous != null && server != null) {
            ServerLevel previousLevel = server.getLevel(previous.dimension());
            if (previousLevel != null && previous.volume() <= REFRESH_LIMIT) {
                woken = refreshObservers(previousLevel, previous);
            }
        }
        FdevoCarpetAddition.LOGGER.info(
                "[fca] observer zone cleared ({}), {} observer(s) woken",
                previous == null ? "none" : previous.encode(), woken);
        return woken;
    }

    /** 把区域里所有侦测器重新排一次 tick：规则关掉后它们要恢复工作。 */    private static int refreshObservers(ServerLevel level, ObserverZoneRegion region) {
        int woken = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = region.min().getX(); x <= region.max().getX(); x++) {
            for (int y = region.min().getY(); y <= region.max().getY(); y++) {
                for (int z = region.min().getZ(); z <= region.max().getZ(); z++) {
                    cursor.set(x, y, z);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (state.getBlock() instanceof ObserverBlock) {
                        level.scheduleTick(cursor.immutable(), state.getBlock(), 2);
                        woken++;
                    }
                }
            }
        }
        return woken;
    }
}
