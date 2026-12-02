package com.fdevo.carpetaddition.helpers.rule.infiniteBeacon;

import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * 「无限增益」：规则开启时，所有玩家常驻信标能给的 6 种效果，除生命恢复外都是 II 级，时长无限。
 *
 * <p>信标满级能给的正是这 6 种：速度、急迫、抗性提升、跳跃提升、力量、生命恢复。原版信标是
 * 「范围 + 每 4 秒续一次」，这里去掉范围与续期，直接给 {@code duration = -1}（原版的无限时长）
 * 的实例，玩家离开信标范围也不会掉——这就是规则名里「无限」的含义。</p>
 *
 * <p>每个 tick 只做「缺了才补、时长或等级不对才重下」的检查，不每 tick 覆盖：玩家自己喝药水
 * 拿到的更高级效果不会被我们压回去，只有这 6 种效果的<em>无限</em>实例会被我们管理。</p>
 *
 * <p>规则关掉时只清理 {@code duration == -1} 的那 6 种实例，正常人喝的有限时长药水不受影响。</p>
 */
public final class InfiniteBeaconHelper {

    private record Buff(Holder<MobEffect> effect, int amplifier) {
    }

    /** 等级是 amplifier（0 = I 级），生命恢复按原版信标保持 I 级。 */
    private static final List<Buff> BUFFS = List.of(
            new Buff(MobEffects.SPEED, 1),
            new Buff(MobEffects.HASTE, 1),
            new Buff(MobEffects.RESISTANCE, 1),
            new Buff(MobEffects.JUMP_BOOST, 1),
            new Buff(MobEffects.STRENGTH, 1),
            new Buff(MobEffects.REGENERATION, 0));

    private static final int INFINITE = -1;

    private InfiniteBeaconHelper() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(InfiniteBeaconHelper::onTick);
    }

    private static void onTick(MinecraftServer server) {
        if (!FdevoSettings.infiniteBeacon) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            apply(player);
        }
    }

    public static void apply(ServerPlayer player) {
        for (Buff buff : BUFFS) {
            MobEffectInstance current = player.getEffect(buff.effect());
            if (current != null
                    && current.getDuration() == INFINITE
                    && current.getAmplifier() == buff.amplifier()) {
                continue;
            }
            player.addEffect(new MobEffectInstance(
                    buff.effect(), INFINITE, buff.amplifier(), false, false, true));
        }
    }

    public static void applyAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            apply(player);
        }
    }

    public static void clearAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            clear(player);
        }
    }

    public static void clear(ServerPlayer player) {
        for (Buff buff : BUFFS) {
            MobEffectInstance current = player.getEffect(buff.effect());
            if (current != null && current.getDuration() == INFINITE) {
                player.removeEffect(buff.effect());
            }
        }
    }
}
