package com.fdevo.carpetaddition.helpers.rule.observerZone;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.api.EnvType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * 把侦测器选区的两个角同步给客户端，让生存助手画那个红框。
 *
 * <p>为什么不在客户端自己记：选点虽然发生在客户端，但「区域生效」这件事由服务端决定，
 * 而且换机器/重进服务器后客户端什么都不知道。所以以服务端为准，区域一变就推一份。</p>
 */
public record ObserverZonePayload(boolean present, String dimension, BlockPos min, BlockPos max)
        implements CustomPacketPayload {

    public static final Identifier PAYLOAD_ID = Identifier.fromNamespaceAndPath(
            FdevoCarpetAddition.MOD_ID, "observer_zone");

    public static final Type<ObserverZonePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, ObserverZonePayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBoolean(payload.present);
                buf.writeUtf(payload.dimension, 128);
                buf.writeBlockPos(payload.min);
                buf.writeBlockPos(payload.max);
            },
            buf -> new ObserverZonePayload(
                    buf.readBoolean(), buf.readUtf(128), buf.readBlockPos(), buf.readBlockPos()));

    public static final ObserverZonePayload NONE =
            new ObserverZonePayload(false, "", BlockPos.ZERO, BlockPos.ZERO);

    public static ObserverZonePayload of(ObserverZoneRegion region) {
        if (region == null) {
            return NONE;
        }
        return new ObserverZonePayload(true, region.dimension().identifier().toString(),
                region.min(), region.max());
    }

    /** 只在服务端调用：注册 S2C 载荷类型，并在玩家进服时补发当前区域。 */
    public static void register() {
        // 框是生存助手画的：同一个客户端里装在一起时由它注册这个通道（它那边的载荷类与这里一一对应），
        // 两边都注册会撞车。专用服务端上生存助手就算在 mods 里也不画画，所以照常注册。
        FabricLoader loader = FabricLoader.getInstance();
        boolean rendererPresent = loader.getEnvironmentType() == EnvType.CLIENT
                && loader.isModLoaded("fdevo-survival-assistant");
        if (!rendererPresent) {
            PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        }
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (player != null) {
                sendTo(player);
            }
        });
    }

    /** 把当前区域（可能是空的）发给一个玩家。 */
    public static void sendTo(ServerPlayer player) {
        if (player == null || !ServerPlayNetworking.canSend(player, TYPE)) {
            return;
        }
        ObserverZonePayload payload = FdevoSettings.observerZone
                ? of(ObserverZoneState.region())
                : NONE;
        ServerPlayNetworking.send(player, payload);
    }

    /** 广播给所有在线玩家。 */
    public static void broadcast(MinecraftServer server) {
        if (server == null) {
            return;
        }
        ObserverZonePayload payload = FdevoSettings.observerZone
                ? of(ObserverZoneState.region())
                : NONE;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(player, TYPE)) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
