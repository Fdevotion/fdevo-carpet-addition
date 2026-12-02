package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 游商无限交易。
 *
 * <p>原版「交易一次就涨一次 uses、涨到 maxUses 就锁死」全部发生在
 * {@link AbstractVillager#notifyTrade(MerchantOffer)} 的第一句话：
 * {@code offer.increaseUses()}。所以只把这一个调用点按规则短路掉，
 * 其余（经验、成就触发器、音效、价格浮动的记账）都保持原样。</p>
 *
 * <p>为什么只对游商生效：{@link AbstractVillager} 同时是村民的父类，直接取消会让村民也无限交易。
 * 用 {@code instanceof WanderingTrader} 把范围收窄到游商。</p>
 */
@Mixin(AbstractVillager.class)
public abstract class TraderTradeMixin {

    @Redirect(
            method = "notifyTrade",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/trading/MerchantOffer;increaseUses()V"))
    private void fca$keepWanderingTraderTradesOpen(MerchantOffer offer) {
        if (FdevoSettings.infiniteTraderTrades && (Object) this instanceof WanderingTrader) {
            return;
        }
        offer.increaseUses();
    }
}
