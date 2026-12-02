package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.silkTouchSpawner.SilkTouchSpawnerHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在 {@code Block#playerDestroy} 的 HEAD 上挂「精准采集刷怪笼」。
 *
 * <p>为什么不把 mixin 挂在 {@code SpawnerBlock} 上：{@code SpawnerBlock} 没有覆盖
 * {@code playerDestroy}（它是从 {@code Block} 继承的），注入点必须落在真正声明这个方法的类里，
 * 所以这里挂 {@code Block}，由 helper 自己判断「是不是刷怪笼、是不是精准采集」。
 * 刷怪笼之外的分支第一行就返回，开销只是一次 {@code boolean} 判断。</p>
 *
 * <p>必须在 HEAD 而不是 RETURN：原版 {@code playerDestroy} 调完 {@code dropResources} 之后
 * 方块实体就要被移除，只有 HEAD 这一层还读得到 {@code SpawnerBlockEntity} 里的生物数据。</p>
 */
@Mixin(Block.class)
public abstract class BlockPlayerDestroyMixin {

    @Inject(method = "playerDestroy", at = @At("HEAD"))
    private void fca$silkTouchSpawner(ServerLevel level,
                                      ServerPlayer player,
                                      BlockPos pos,
                                      BlockState state,
                                      BlockEntity blockEntity,
                                      ItemStack tool,
                                      CallbackInfo ci) {
        SilkTouchSpawnerHelper.dropSpawnerWithData(level, player, pos, state, blockEntity, tool);
    }
}
