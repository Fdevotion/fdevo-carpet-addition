package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.deepslateGenerator.DeepslateGeneratorHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 深板岩刷石机（二）：岩浆方块旁边有水时，原版把流动岩浆换成圆石，改在地表以下换成深板岩圆石。
 *
 * <p>{@code LiquidBlock#shouldSpreadLiquid} 里只有一个 {@code defaultBlockState()} 调用点，
 * 但源头岩浆那一支给的是黑曜石——这里对源头放行，只替换圆石。</p>
 */
@Mixin(LiquidBlock.class)
public class LiquidBlockDeepslateMixin {

    @Inject(
            method = "shouldSpreadLiquid",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"
            ),
            cancellable = true
    )
    private void fca$deepslateInsteadOfCobblestone(Level level, BlockPos pos, BlockState state,
                                                   CallbackInfoReturnable<Boolean> cir) {
        if (!DeepslateGeneratorHooks.shouldReplace(level, pos)) {
            return;
        }
        // 源头岩浆旁边放水得到的是黑曜石，那是常用玩法，不拦。
        if (level.getFluidState(pos).isSource()) {
            return;
        }
        DeepslateGeneratorHooks.placeCobbledDeepslate(level, pos);
        cir.setReturnValue(false);
    }
}
