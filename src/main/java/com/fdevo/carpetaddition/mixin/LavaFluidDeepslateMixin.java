package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.deepslateGenerator.DeepslateGeneratorHooks;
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
 * 深板岩刷石机（一）：岩浆往下流进水里时，原版把水换成石头，改在地表以下换成深板岩圆石。
 *
 * <p>注入点是 {@code LavaFluid#spreadTo} 里那次 {@code Block#defaultBlockState()}，和凝灰岩刷石机
 * 是同一个调用点；两条规则互斥（深暗之域只给凝灰岩，其余洞穴群系都不换），所以不会互相取消。</p>
 */
@Mixin(LavaFluid.class)
public class LavaFluidDeepslateMixin {

    @Inject(
            method = "spreadTo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"
            ),
            cancellable = true
    )
    private void fca$deepslateInsteadOfStone(LevelAccessor worldAccess, BlockPos pos, BlockState state,
                                             Direction direction, FluidState fluidState, CallbackInfo ci) {
        if (!(worldAccess instanceof Level level)) {
            return;
        }
        if (!DeepslateGeneratorHooks.shouldReplace(level, pos)) {
            return;
        }
        DeepslateGeneratorHooks.placeCobbledDeepslate(level, pos);
        ci.cancel();
    }
}
