package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.rule.noAirbornePenalty.DdsAirborneCompat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 禁止空中挖掘惩罚（noAirborneMiningPenalty）。
 *
 * <p>原版 {@link Player#getDestroySpeed(BlockState)} 的最后一段是：
 * <pre>
 *   if (!this.onGround()) {
 *       f /= 5.0F;   // 这一行就是「离地挖得慢 5 倍」
 *   }
 *   return f;
 * </pre>
 * 规则开启时，在方法返回处把被除以 5 的结果乘回 5，等于没衰减。
 *
 * <p>为什么不用 {@code @ModifyConstant} 改那个 5.0F：carpet-dds-addition 也用
 * {@code @ModifyConstant} 改同一个常量，Mixin 只允许一个，于是我们那个注入会被直接跳过
 * （日志里 {@code @ModifyConstant conflict. Skipping fdevo.mixins.json:NoAirborneMiningPenaltyMixin}），
 * 规则静默失效。改成拦截返回值就不会和它抢注入点。
 *
 * <p>dds 的规则要是也开着，它已经把那一下除法变成除 1 了，这时再乘 5 会快 5 倍 ——
 * 所以先问一下它的规则状态（见 {@link DdsAirborneCompat}），开着就交给它处理。
 *
 * <p>客户端也要生效：挖掘进度是客户端预测 + 服务端权威，两边判定不一致会出现
 * 「客户端还在挖、服务端已经掉方块」的错位。
 */
@Mixin(Player.class)
public abstract class NoAirborneMiningPenaltyMixin {
    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void fca$undoAirbornePenalty(BlockState state, CallbackInfoReturnable<Float> cir) {
        if (!FdevoSettings.noAirborneMiningPenalty) {
            return;
        }
        Player self = (Player) (Object) this;
        if (self.onGround()) {
            return;
        }
        if (DdsAirborneCompat.ruleEnabled()) {
            // dds 已经把除数改成 1 了，它算出来的就是「不惩罚」的值。
            return;
        }
        float speed = cir.getReturnValueF();
        if (speed > 0.0F) {
            cir.setReturnValue(speed * 5.0F);
        }
    }
}
