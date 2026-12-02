package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 禁用水下挖掘惩罚（noSubmergedMiningPenalty）。
 *
 * <p>原版 {@link Player#getDestroySpeed} 里有一段：
 * <pre>
 *   if (this.isEyeInFluid(FluidTags.WATER)) {
 *       f *= this.getAttribute(Attributes.SUBMERGED_MINING_SPEED).getValue();
 *   }
 * </pre>
 * 这个属性默认 0.2，也就是水下挖得慢 5 倍（附魔「水下速掘」是通过抬高这个属性值实现的，
 * 不是另一个分支）。所以这里把这一处 {@code AttributeInstance#getValue()} 的返回值换成 1.0，
 * 就等于「水下与陆上一样快」。
 *
 * <p>为什么不是把属性本身改掉：属性是玩家共享的状态，改它要么写进玩家 NBT、要么影响其它
 * 读同一个属性的逻辑（比如水下速掘的附魔计算），而这里只想影响挖掘速度这一个乘数。
 *
 * <p>只在规则开启时替换；关掉返回属性原值，水下速掘照常生效。
 */
@Mixin(Player.class)
public abstract class NoSubmergedMiningPenaltyMixin {
    @Redirect(
            method = "getDestroySpeed",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"
            )
    )
    private double fca$ignoreSubmergedPenalty(AttributeInstance instance) {
        return FdevoSettings.noSubmergedMiningPenalty ? 1.0D : instance.getValue();
    }
}
