package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.endGateway.EggGatewayBeam;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 折跃门每 tick 都会走 {@code TheEndGatewayBlockEntity#portalTick}（静态 ticker），
 * 在这里挂一下，给「龙蛋折跃门」补上红/蓝光柱粒子。
 *
 * <p>不额外开一个全局 tick 事件：原版 ticker 本身就是「每门每 tick 一次」的天然钩子，
 * 方块不在加载区块里时它也不会被调用，省掉自己扫世界的开销。</p>
 */
@Mixin(TheEndGatewayBlockEntity.class)
public abstract class EndGatewayPortalTickMixin {

    @Inject(method = "portalTick", at = @At("TAIL"))
    private static void fca$coloredBeam(Level level, BlockPos pos, BlockState state,
                                        TheEndGatewayBlockEntity gateway, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel) {
            EggGatewayBeam.tick(serverLevel, pos);
        }
    }
}
