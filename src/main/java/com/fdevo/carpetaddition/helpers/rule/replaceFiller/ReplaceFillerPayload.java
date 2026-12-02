package com.fdevo.carpetaddition.helpers.rule.replaceFiller;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * 把「替换投影容器填充物」的两条规则值同步给客户端：总开关 + 容器类型过滤。
 *
 * <p>真正的替换动作发生在客户端：投影（Litematica）的方块实体数据只存在于客户端内存与
 * {@code .litematic} 文件里，服务端既读不到也写不进去。所以服务端这边只负责把规则推过去，
 * 让客户端的 {@code /fca replace} 知道自己该不该干活、该动哪些容器。</p>
 */
public record ReplaceFillerPayload(boolean enabled, String types) implements CustomPacketPayload {

    public static final Identifier PAYLOAD_ID = Identifier.fromNamespaceAndPath(
            FdevoCarpetAddition.MOD_ID, "replace_filler_state");

    public static final Type<ReplaceFillerPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, ReplaceFillerPayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeBoolean(payload.enabled());
                        buf.writeUtf(payload.types() == null ? "all" : payload.types(), 128);
                    },
                    buf -> new ReplaceFillerPayload(buf.readBoolean(), buf.readUtf(128)));

    @Override
    public Type<ReplaceFillerPayload> type() {
        return TYPE;
    }

    /**
     * 只在第一次调用时注册载荷与 JOIN 补发。
     *
     * <p>入口有两处会调它：mod 主初始化（服务端、客户端都会跑）和客户端入口
     * {@code ReplaceFillerClient}。Fabric 对同一个 payload id 重复注册会直接抛
     * {@code IllegalArgumentException: Packet type ... is already registered!} 并让游戏崩在
     * 启动阶段，所以这里必须幂等 —— 客户端那边改成调本方法，不再自己 register。
     */
    private static boolean registered;

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendTo(handler.getPlayer()));
    }

    public static void sendTo(ServerPlayer player) {
        if (player != null && ServerPlayNetworking.canSend(player, TYPE)) {
            ServerPlayNetworking.send(player, current());
        }
    }

    public static ReplaceFillerPayload current() {
        return new ReplaceFillerPayload(FdevoSettings.replaceFiller,
                FdevoSettings.replaceFillerTypes == null ? "all" : FdevoSettings.replaceFillerTypes);
    }

    public static void broadcast(MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendTo(player);
        }
    }
}
