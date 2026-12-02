package com.fdevo.carpetaddition.helpers.rule.noAirbornePenalty;

import java.lang.reflect.Method;

/**
 * 和 carpet-dds-addition 的「禁止空中挖掘惩罚」规则做兼容。
 *
 * <p>dds 用 {@code @ModifyConstant} 改 {@code Player#getDestroySpeed} 里那个 {@code 5.0F}；
 * 我们以前也这么做，结果 Mixin 判定「同一个常量已经被改过」，直接跳过我们那个 mixin
 * （日志：{@code @ModifyConstant conflict. Skipping fdevo...}），规则静默失效。
 *
 * <p>现在改成「返回值修正」：{@code getDestroySpeed} 返回时，如果离地、规则开着，
 * 就把被除以 5 的终值乘回 5。dds 那边如果也开着，它已经把除数改成 1，
 * 我们再乘 5 就会快 5 倍 —— 所以用它公开的静态方法探一下它的规则状态，开着就什么都不做。
 */
public final class DdsAirborneCompat {
    private static Method ruleGetter;
    private static boolean resolved;

    private DdsAirborneCompat() {
    }

    /**
     * @return dds 的 noAirborneMiningPenalty 规则是不是开着；没装 dds 一律 false
     */
    public static boolean ruleEnabled() {
        if (!resolved) {
            resolved = true;
            try {
                ruleGetter = Class.forName("carpetddsaddition.generated.DDSRules")
                        .getMethod("noAirborneMiningPenalty");
            } catch (Throwable ignored) {
                ruleGetter = null;
            }
        }
        if (ruleGetter == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(ruleGetter.invoke(null));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
