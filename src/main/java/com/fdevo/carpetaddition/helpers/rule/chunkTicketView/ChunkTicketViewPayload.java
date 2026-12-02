package com.fdevo.carpetaddition.helpers.rule.chunkTicketView;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * 把「被区块加载票覆盖的区块」推给客户端，让生存助手把范围画出来。
 *
 * <p>区块坐标用两个 varint 传，另附一个字节标记「强加载（forceload/AMS 那类常驻票）」，
 * 一次最多 {@link #MAX_CHUNKS} 个；超出部分截断——
 * 一个区块加载范围画到 4096 个区块已经远超任何正常的加载器半径，
 * 真的更大时宁可画不全，也不要为了一个 HUD 塞爆网络包。</p>
 */
public record ChunkTicketViewPayload(String dimension, int[] chunkX, int[] chunkZ, byte[] strong)
        implements CustomPacketPayload {

    /** 一次最多发多少个区块。 */
    public static final int MAX_CHUNKS = 4096;

    public static final Identifier PAYLOAD_ID = Identifier.fromNamespaceAndPath(
            FdevoCarpetAddition.MOD_ID, "chunk_ticket_view");

    public static final Type<ChunkTicketViewPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, ChunkTicketViewPayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeUtf(payload.dimension, 128);
                        buf.writeVarInt(payload.chunkX.length);
                        for (int i = 0; i < payload.chunkX.length; i++) {
                            buf.writeVarInt(payload.chunkX[i]);
                            buf.writeVarInt(payload.chunkZ[i]);
                            buf.writeByte(payload.strong.length > i ? payload.strong[i] : 0);
                        }
                    },
                    buf -> {
                        String dimension = buf.readUtf(128);
                        int size = buf.readVarInt();
                        int[] xs = new int[size];
                        int[] zs = new int[size];
                        byte[] strong = new byte[size];
                        for (int i = 0; i < size; i++) {
                            xs[i] = buf.readVarInt();
                            zs[i] = buf.readVarInt();
                            strong[i] = buf.readByte();
                        }
                        return new ChunkTicketViewPayload(dimension, xs, zs, strong);
                    });

    public static final ChunkTicketViewPayload EMPTY =
            new ChunkTicketViewPayload("", new int[0], new int[0], new byte[0]);

    public boolean isEmpty() {
        return this.chunkX.length == 0;
    }

    /**
     * 只在服务端调用：注册 S2C 载荷类型。
     *
     * <p>和侦测器选区一样：客户端装了生存助手时由它注册这个通道（它那边有一份同构的载荷类），
     * 两边都注册会撞车；专用服务端上生存助手就算在 mods 里也不画画，所以照常注册。</p>
     */
    public static void register() {
        FabricLoader loader = FabricLoader.getInstance();
        boolean rendererPresent = loader.getEnvironmentType() == EnvType.CLIENT
                && loader.isModLoaded("fdevo-survival-assistant");
        if (!rendererPresent) {
            PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        }
    }

    /** 把这个玩家的当前维度里、被加载票覆盖的区块发给他。 */
    public static void sendTo(ServerPlayer player) {
        if (player == null || !ServerPlayNetworking.canSend(player, TYPE)) {
            return;
        }
        ChunkTicketViewPayload payload = ChunkTicketViewHelper.collect((ServerLevel) player.level());
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
