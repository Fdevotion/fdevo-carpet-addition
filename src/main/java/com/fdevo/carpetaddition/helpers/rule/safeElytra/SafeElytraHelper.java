package com.fdevo.carpetaddition.helpers.rule.safeElytra;

import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * {@code safeElytra} 的行为：鞘翅滑翔时撞墙不掉血。
 *
 * <p>实现走 Fabric 的 {@link ServerLivingEntityEvents#ALLOW_DAMAGE}（扣血前拦截），
 * 不引入 mixin。对比 Carpet AMS Addition 的 {@code safeFlight}：它注入
 * {@code ServerPlayer#isInvulnerableTo}，语义更"上游"（任何查询无敌性的地方都会返回 true），
 * 但代价是 mixin。两者实测行为一致（{@code /damage} 都返回 invulnerable），除非有别的 mod
 * 依赖 {@code isInvulnerableTo} 的返回值，否则没有理由为此上 mixin。</p>
 *
 * <p>为什么不用判断 {@code isFallFlying()}：原版 {@code fly_into_wall} 只在滑翔撞墙那一刻产生，
 * 而伤害结算时滑翔状态可能已经被同 tick 的碰撞逻辑清掉了，按状态判断会漏。这个伤害源本身就
 * 等价于「高速滑翔撞墙」，直接按伤害源过滤既准确又不会被别的伤害误伤。</p>
 */
public final class SafeElytraHelper {

    private SafeElytraHelper() {
    }

    /** 在 ModInitializer 里调一次，注册伤害拦截回调。 */
    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(SafeElytraHelper::allowDamage);
    }

    /** 返回 false 取消这次伤害。 */
    public static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!FdevoSettings.safeElytra) {
            return true;
        }
        return !(entity instanceof ServerPlayer) || !source.is(DamageTypes.FLY_INTO_WALL);
    }
}
