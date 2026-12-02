package com.fdevo.carpetaddition.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 让「可生成的返回传送门」能把新传送门登记进末地之战：写 {@code exitPortalLocation}，
 * 再借原版 {@code spawnExitPortal(boolean)} 把基岩 / 末地石 / 传送门方块铺出来。
 *
 * <p>这两个成员在原版都是私有的：{@code exitPortalLocation} 是字段，{@code spawnExitPortal}
 * 是方法。登记进去之后，原版的「摆 4 个末影水晶复活末影龙」就会以这座新传送门为中心。</p>
 */
@Mixin(EnderDragonFight.class)
public interface EnderDragonFightAccessor {

    @Accessor("exitPortalLocation")
    void fca$setExitPortalLocation(BlockPos pos);

    @Invoker("spawnExitPortal")
    void fca$spawnExitPortal(boolean active);
}
