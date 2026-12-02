package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.tuffGenerator.TuffGeneratorHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 凝灰岩刷石机（一）：岩浆往下流进水里时，原版在这里把水换成石头，改在深暗之域换成凝灰岩。
 *
 * <p>注入点是 {@code LavaFluid#spreadTo} 里那次 {@code Block#defaultBlockState()} —— 也就是
 * 原版构造石头方块状态的地方；命中后直接放凝灰岩并取消原逻辑，后面的 {@code fizz} 不再执行。</p>
 */
@Mixin(LavaFluid.class)
public class LavaFluidTuffMixin {

    @Inject(
            method = "spreadTo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"
            ),
            cancellable = true
    )
    private void fca$tuffInsteadOfStone(LevelAccessor worldAccess, BlockPos pos, BlockState state,
                                        Direction direction, FluidState fluidState, CallbackInfo ci) {
        if (!(worldAccess instanceof Level level)) {
            return;
        }
        if (!TuffGeneratorHooks.shouldReplace(level, pos)) {
            return;
        }
        TuffGeneratorHooks.placeTuff(level, pos, state);
        ci.cancel();
    }
}
