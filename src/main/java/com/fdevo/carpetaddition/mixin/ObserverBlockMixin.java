package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.observerZone.ObserverZoneState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让「选区内的侦测器」彻底变哑巴。
 *
 * <p>侦测器只有两条输出路径：{@code tick}（延时 2 tick 后发一次脉冲）和
 * {@code updateShape}（朝向的方块变了就立刻排 tick）；输出则走 {@code getSignal} /
 * {@code getDirectSignal}。这两组都要拦，否则「不 tick 但还会被邻居更新」会漏，
 * 「不更新但还能输出信号」也会漏。</p>
 *
 * <p>{@code onPlace} / {@code affectNeighborsAfterRemoval} 也拦：放下或挖掉侦测器时它会主动
 * 推一次邻居，那也算「侦测器生效」。</p>
 *
 * <p>所有注入都在 HEAD 处判定，判定本身是「规则开关 → 有没有区域 → 比三次坐标」，
 * 没开规则时等于多了几次静态读，开销可以忽略。</p>
 */
@Mixin(ObserverBlock.class)
public abstract class ObserverBlockMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void fca$cancelTick(BlockState state, ServerLevel level, BlockPos pos,
                                RandomSource random, CallbackInfo ci) {
        if (ObserverZoneState.disablesObserver(level, pos)) {
            ci.cancel();
        }
    }

    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void fca$cancelUpdateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                       BlockPos pos, Direction direction, BlockPos neighborPos,
                                       BlockState neighborState, RandomSource random,
                                       CallbackInfoReturnable<BlockState> cir) {
        if (level instanceof Level asLevel && ObserverZoneState.disablesObserver(asLevel, pos)) {
            // 形状不变、也不 scheduleTick：侦测器看起来就是「没反应」。
            cir.setReturnValue(state);
        }
    }

    @Inject(method = "updateNeighborsInFront", at = @At("HEAD"), cancellable = true)
    private void fca$cancelUpdateNeighborsInFront(Level level, BlockPos pos, BlockState state,
                                                  CallbackInfo ci) {
        if (ObserverZoneState.disablesObserver(level, pos)) {
            ci.cancel();
        }
    }

    @Inject(method = "getSignal", at = @At("HEAD"), cancellable = true)
    private void fca$cancelWeakPower(BlockState state, BlockGetter level, BlockPos pos,
                                     Direction direction, CallbackInfoReturnable<Integer> cir) {
        if (ObserverZoneState.disablesObserver(level, pos)) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "getDirectSignal", at = @At("HEAD"), cancellable = true)
    private void fca$cancelStrongPower(BlockState state, BlockGetter level, BlockPos pos,
                                       Direction direction, CallbackInfoReturnable<Integer> cir) {
        if (ObserverZoneState.disablesObserver(level, pos)) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "onPlace", at = @At("HEAD"), cancellable = true)
    private void fca$cancelOnPlace(BlockState state, Level level, BlockPos pos,
                                   BlockState oldState, boolean movedByPiston, CallbackInfo ci) {
        if (ObserverZoneState.disablesObserver(level, pos)) {
            ci.cancel();
        }
    }

    @Inject(method = "affectNeighborsAfterRemoval", at = @At("HEAD"), cancellable = true)
    private void fca$cancelAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
                                        boolean movedByPiston, CallbackInfo ci) {
        if (ObserverZoneState.disablesObserver(level, pos)) {
            ci.cancel();
        }
    }
}
