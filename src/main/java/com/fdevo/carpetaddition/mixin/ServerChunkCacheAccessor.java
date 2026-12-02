package com.fdevo.carpetaddition.mixin;

import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.TicketStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 从 {@code ServerChunkCache} 里取这个维度自己的加载票表（每个维度一份，存在 chunk cache 上）。
 */
@Mixin(ServerChunkCache.class)
public interface ServerChunkCacheAccessor {

    @Accessor("ticketStorage")
    TicketStorage fca$ticketStorage();
}
