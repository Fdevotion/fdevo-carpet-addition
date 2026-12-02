package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.shulkerPickup.ShulkerPickupHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 方块掉落物直接进背包：在「玩家破坏方块」的整个调用期间打开标记。
 *
 * <p>移植自 carpet-hao 的 {@code directBlockDrops}：它的窗口开在
 * {@code ServerPlayerGameMode#destroyBlock} 的 HEAD/RETURN 上，而不是某一次
 * {@code dropResources}，这样 {@code spawnAfterBreak} 之类延后生成的掉落物也会被收走。</p>
 *
 * <p>窗口之外（爆炸、漏斗、生物死亡、命令生成）不受影响，因为标记只在当前线程的这一小段时间里有值。</p>
 */
@Mixin(ServerPlayerGameMode.class)
public class ServerPlayerGameModeMixin {

    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "destroyBlock", at = @At("HEAD"))
    private void fca$beginDirectDrops(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        ShulkerPickupHelper.beginBreaking(player);
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void fca$endDirectDrops(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        ShulkerPickupHelper.endBreaking();
    }
}
