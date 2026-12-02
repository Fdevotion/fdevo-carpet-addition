package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 不会消失的游商。
 *
 * <p>原版游商的消失逻辑在私有方法 {@code maybeDespawn()} 里：{@code despawnDelay} 每 tick 减一，
 * 减到 0 就 {@code discard()}。给它命名并不会让它免疫——名字不在这个判定里。
 * 所以规则开着且实体有自定义名字时，直接取消这个方法，倒计时永远不动。</p>
 *
 * <p>没命名的游商保持原样：到点还是走，否则世界里会越积越多。</p>
 */
@Mixin(WanderingTrader.class)
public abstract class WanderingTraderDespawnMixin {

    @Inject(method = "maybeDespawn", at = @At("HEAD"), cancellable = true)
    private void fca$keepNamedTraderAlive(CallbackInfo ci) {
        if (!FdevoSettings.persistentNamedTrader) {
            return;
        }
        WanderingTrader self = (WanderingTrader) (Object) this;
        if (self.hasCustomName()) {
            ci.cancel();
        }
    }
}
