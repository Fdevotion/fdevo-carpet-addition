package com.fdevo.carpetaddition.helpers.rule.infiniteWaterBottle;

import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;

/**
 * 「无限水瓶」：副手拿着水桶时，主手的水瓶怎么用都不消耗。
 *
 * <p>判据只有三条——规则开着、主手是水瓶、副手是水桶。满足就把主手的水瓶当「取之不尽」，
 * 具体有两个落点：</p>
 * <ul>
 *   <li>原版把水瓶当消耗品用的场合（喝、投掷前的那些路径）：这里在 {@link UseItemCallback}
 *       里直接接管，放一声喝的音效就返回 {@link InteractionResult#SUCCESS}，物品栏一个格子都不动。</li>
 *   <li>本模组的「手动氧化铜制方块」规则：那边调 {@link #keepOnUse(Player)} 决定要不要扣瓶子。</li>
 * </ul>
 *
 * <p>为什么不去改 {@code ItemStack.shrink}：那是所有物品共用的入口，拦在那里等于把整局游戏的水瓶
 * 都变成无限的，副作用不可控；只在「玩家主动使用」这个事件上判断，范围最小。</p>
 *
 * <p>副手的水桶只是「凭证」，不会被扣掉，也不会被换成空桶——规则名是「无限水瓶」，
 * 不是「无限水桶」，改水桶的语义超出了这条规则的承诺。</p>
 */
public final class InfiniteWaterBottleHelper {

    private InfiniteWaterBottleHelper() {
    }

    public static void register() {
        UseItemCallback.EVENT.register(InfiniteWaterBottleHelper::onUseItem);
    }

    private static InteractionResult onUseItem(Player player, Level level, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!keepOnUse(player)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS,
                    0.5F, serverLevel.getRandom().nextFloat() * 0.1F + 0.9F);
        }
        return InteractionResult.SUCCESS;
    }

    /** 这次「用主手物品」该不该保住水瓶（规则开 + 主手水瓶 + 副手水桶）。 */
    public static boolean keepOnUse(Player player) {
        return FdevoSettings.infiniteWaterBottle
                && isWaterBottle(player.getMainHandItem())
                && hasWaterBucketOffhand(player);
    }

    public static boolean hasWaterBucketOffhand(Player player) {
        return player.getOffhandItem().getItem() == Items.WATER_BUCKET;
    }

    public static boolean isWaterBottle(ItemStack stack) {
        if (stack.getItem() != Items.POTION) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.WATER);
    }
}
