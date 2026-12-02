package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.tuffGenerator.TuffGeneratorHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 凝灰岩刷石机（二）：岩浆方块旁边有水时，原版把流动岩浆换成圆石，改在深暗之域换成凝灰岩。
 *
 * <p>{@code LiquidBlock#shouldSpreadLiquid} 里只有一个 {@code defaultBlockState()} 调用点，
 * 但它前面会先算产物（源头岩浆 → 黑曜石、流动岩浆 → 圆石）；这里在调用点拦截，只把「圆石」这一种
 * 换成凝灰岩，黑曜石保持原样。</p>
 */
@Mixin(LiquidBlock.class)
public class LiquidBlockTuffMixin {

    @Inject(
            method = "shouldSpreadLiquid",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"
            ),
            cancellable = true
    )
    private void fca$tuffInsteadOfCobblestone(Level level, BlockPos pos, BlockState state,
                                              CallbackInfoReturnable<Boolean> cir) {
        if (!TuffGeneratorHooks.shouldReplace(level, pos)) {
            return;
        }
        // 只处理「流动岩浆 + 水 = 圆石」这一支；这一格的流体是源头时原版给的是黑曜石，不拦。
        if (level.getFluidState(pos).isSource()) {
            return;
        }
        TuffGeneratorHooks.placeTuff(level, pos, state);
        cir.setReturnValue(false);
    }
}
