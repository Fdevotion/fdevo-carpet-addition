package com.fdevo.carpetaddition.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.server.level.Ticket;
import net.minecraft.world.level.TicketStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * 读加载票表：{@code TicketStorage} 只暴露「某区块有哪些票」，没有「全部票」的遍历入口，
 * 而范围显示需要的正是整张表，所以直接把内部 map 读出来。
 */
@Mixin(TicketStorage.class)
public interface TicketStorageAccessor {

    @Accessor("tickets")
    Long2ObjectOpenHashMap<List<Ticket>> fca$tickets();
}
