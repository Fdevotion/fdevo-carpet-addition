package com.fdevo.carpetaddition.helpers.rule.chunkTicketView;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.mixin.ServerChunkCacheAccessor;
import com.fdevo.carpetaddition.mixin.TicketStorageAccessor;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.TicketStorage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 「区块加载范围」规则的服务端一半：把当前维度里被**非玩家**加载票覆盖的区块收集起来推给客户端。
 *
 * <p>为什么要读加载票而不是「服务端已经加载的区块」：玩家视野里的区块也是加载的，
 * 全画出来等于把整个视距涂成橙色，没有信息量。这里只认加载票，并且跳过玩家自身
 * 的 {@code player_loading} / {@code player_simulation}，剩下的就是力场加载、
 * 传送门、末影珍珠、以及 AMS 那类方块加载器（音符盒/钟/活塞……）真正撑起来的范围。</p>
 *
 * <p>加载票只记在中心区块上，覆盖半径藏在票的级别里（{@code level = 33 - radius}，
 * 见 {@code TicketStorage#addTicketWithRadius}），所以这里按级别把半径还原出来，
 * 再铺成方块。</p>
 */
public final class ChunkTicketViewHelper {

    /** 完整区块的票级别；级别比它低多少，就说明半径有多大。 */
    private static final int FULL_CHUNK_LEVEL = 33;
    /** 票级别 → 是否达到“实体运算”档（强加载）。用原版 FullChunkStatus 判，不写魔法数字。 */
    private static boolean isEntityTicking(int ticketLevel) {
        try {
            // 强加载 = 实体运算档（原版 <=31）。传入的是“这一块自己的票等级”，
            // 不是整张票的等级，所以这里用 ENTITY_TICKING 就不会把外圈错算成强加载。
            return ChunkLevel.fullStatus(ticketLevel).ordinal()
                    >= FullChunkStatus.ENTITY_TICKING.ordinal();
        } catch (RuntimeException e) {
            return false;
        }
    }
    /** 半径上限，防止有人用一个超大票把包撑爆。 */
    private static final int MAX_RADIUS = 32;
    /** 每 tick 收集太浪费，10 tick（半秒）刷新一次已经足够跟手。 */
    private static final int REFRESH_INTERVAL = 10;

    /** 玩家 → 上次发过去的内容指纹，没变就不发包。 */
    private static final Map<UUID, Long> LAST_SENT = new HashMap<>();
    private static int tickCounter;

    private ChunkTicketViewHelper() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter < REFRESH_INTERVAL) {
                return;
            }
            tickCounter = 0;
            if (!FdevoSettings.chunkTicketView) {
                return;
            }
            for (ServerLevel level : server.getAllLevels()) {
                ChunkTicketViewPayload payload = collect(level);
                long fingerprint = fingerprint(payload);
                for (ServerPlayer player : level.players()) {
                    Long last = LAST_SENT.get(player.getUUID());
                    if (last != null && last == fingerprint && player.level() == level) {
                        continue;
                    }
                    if (ServerPlayNetworking.canSend(player, ChunkTicketViewPayload.TYPE)) {
                        ServerPlayNetworking.send(player, payload);
                        LAST_SENT.put(player.getUUID(), fingerprint);
                    }
                }
            }
        });
    }

    /** 规则被切换时调用：打开就立刻推一份，关掉就推空包让客户端把框擦掉。 */
    public static void onRuleChanged(MinecraftServer server) {
        if (server == null) {
            return;
        }
        LAST_SENT.clear();
        if (!FdevoSettings.chunkTicketView) {
            sendEmpty(server);
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            ChunkTicketViewPayload payload = collect(level);
            for (ServerPlayer player : level.players()) {
                if (ServerPlayNetworking.canSend(player, ChunkTicketViewPayload.TYPE)) {
                    ServerPlayNetworking.send(player, payload);
                    LAST_SENT.put(player.getUUID(), fingerprint(payload));
                }
            }
        }
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            count += collect(level).chunkX().length;
        }
        FdevoCarpetAddition.LOGGER.info("[fca] chunk ticket view enabled ({} chunk(s) with loader tickets)", count);
    }

    public static void sendEmpty(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(player, ChunkTicketViewPayload.TYPE)) {
                ServerPlayNetworking.send(player, ChunkTicketViewPayload.EMPTY);
            }
        }
        LAST_SENT.clear();
    }

    /** 收集这个维度里被非玩家加载票覆盖的所有区块。 */
    public static ChunkTicketViewPayload collect(ServerLevel level) {
        TicketStorage storage = ((ServerChunkCacheAccessor) level.getChunkSource()).fca$ticketStorage();
        LongOpenHashSet covered = new LongOpenHashSet();
        Long2ByteOpenHashMap strong = new Long2ByteOpenHashMap();
        if (storage != null) {
            for (var entry : ((TicketStorageAccessor) (Object) storage).fca$tickets().entrySet()) {
                long packed = entry.getKey();
                int centerX = ChunkPos.getX(packed);
                int centerZ = ChunkPos.getZ(packed);
                for (Ticket ticket : entry.getValue()) {
                    if (!isLoaderTicket(ticket.getType())) {
                        continue;
                    }
                    int baseLevel = ticket.getTicketLevel();
                    int radius = Math.min(MAX_RADIUS, Math.max(0, FULL_CHUNK_LEVEL - baseLevel));
                    // 强加载要看**每个区块自己的票等级**，而不是整张票的等级：
                    // 一张 level 30 的票会铺出 7x7，center 是 30、往外每圈 +1（31/32/33）。
                    // 原版把 <=31 算 ENTITY_TICKING，所以只有 center + 第一圈（3x3）是强加载，
                    // 外面两圈只是方块刻/边界级加载 —— 正好对上 AMS 音符盒「3x3 强、7x7 弱」。
                    boolean forcedTicket = isForcedTicket(ticket.getType());
                    for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            int chunkLevel = baseLevel + Math.max(Math.abs(dx), Math.abs(dz));
                            if (chunkLevel > FULL_CHUNK_LEVEL) {
                                continue;
                            }
                            long packedChunk = ChunkPos.pack(centerX + dx, centerZ + dz);
                            covered.add(packedChunk);
                            if (forcedTicket || isEntityTicking(chunkLevel)) {
                                strong.put(packedChunk, (byte) 1);
                            }
                            if (covered.size() > ChunkTicketViewPayload.MAX_CHUNKS) {
                                return toPayload(level, covered, strong);
                            }
                        }
                    }
                }
            }
        }
        return toPayload(level, covered, strong);
    }

    private static ChunkTicketViewPayload toPayload(ServerLevel level, LongOpenHashSet covered,
                                                    Long2ByteOpenHashMap strong) {
        int size = Math.min(covered.size(), ChunkTicketViewPayload.MAX_CHUNKS);
        int[] xs = new int[size];
        int[] zs = new int[size];
        byte[] flags = new byte[size];
        int i = 0;
        var iterator = covered.iterator();
        while (iterator.hasNext() && i < size) {
            long packed = iterator.nextLong();
            xs[i] = ChunkPos.getX(packed);
            zs[i] = ChunkPos.getZ(packed);
            flags[i] = strong.getOrDefault(packed, (byte) 0);
            i++;
        }
        return new ChunkTicketViewPayload(level.dimension().identifier().toString(), xs, zs, flags);
    }

    /**
     * 强加载 = 常驻票：{@code /forceload} 与 AMS 那类区块加载器用的 {@code FORCED}，
     * 以及任何会写进存档的持久票。传送门、末影珍珠、末地龙这类是「弱加载」，用完就没了。
     */
    private static boolean isForcedTicket(TicketType type) {
        return type == TicketType.FORCED || type.persist();
    }

    /** 玩家自己的票不算——它们只是把视距内的区块撑起来，不是「额外的加载范围」。 */
    private static boolean isLoaderTicket(TicketType type) {
        if (type == TicketType.PLAYER_LOADING || type == TicketType.PLAYER_SIMULATION
                || type == TicketType.UNKNOWN || type == TicketType.SPAWN_SEARCH) {
            return false;
        }
        if (!type.doesLoad()) {
            return false;
        }
        Identifier id = BuiltInRegistries.TICKET_TYPE.getKey(type);
        return id == null || !id.getPath().startsWith("player_");
    }

    private static long fingerprint(ChunkTicketViewPayload payload) {
        long hash = payload.dimension().hashCode();
        for (int i = 0; i < payload.chunkX().length; i++) {
            hash = hash * 31L + ChunkPos.pack(payload.chunkX()[i], payload.chunkZ()[i]);
        }
        return hash * 31L + payload.chunkX().length;
    }

}