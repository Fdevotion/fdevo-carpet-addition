package com.fdevo.carpetaddition.helpers.rule.endGateway;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 可生成的末地折跃门：按原版摆放铺好 12 格基岩，中间放一个龙蛋，
 * 拿打火石右键龙蛋，就把龙蛋换成末地折跃门方块。
 *
 * <p>要求的 12 格基岩取自原版 {@code EndGatewayFeature#place}：以龙蛋为原点，
 * {@code y=0} 整层是空的（只有中心那格将来变成折跃门），
 * {@code y=±1} 是「十字」5 格基岩，{@code y=±2} 只有柱心 1 格基岩
 * （5 + 5 + 1 + 1 = 12）。四个斜角与原版一样留空。</p>
 *
 * <p>为什么用 Fabric 的右键事件而不是 mixin {@code DragonEggBlock}：龙蛋自己的
 * {@code useWithoutItem} 只处理「传送走」，打火石点它本来就落到 {@code useOn}，
 * 事件层足够，也不用担心把原版行为挡掉。</p>
 */
public final class EndGatewayHelper {

    private EndGatewayHelper() {
    }

    /** 12 格基岩相对龙蛋的偏移（原版 {@code EndGatewayFeature} 的布局）。 */
    private static final int[][] BEDROCK_OFFSETS = {
            // y = ±1：十字 5 格（柱心 + 四个边）
            {0, 1, 0}, {0, -1, 0},
            {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
            {0, 1, 1}, {0, 1, -1}, {0, -1, 1}, {0, -1, -1},
            // y = ±2：柱心
            {0, 2, 0}, {0, -2, 0},
    };

    public static void register() {
        UseBlockCallback.EVENT.register(EndGatewayHelper::onUseBlock);
    }

    /** 这一组 12 格是不是全是基岩。 */
    public static boolean hasVanillaBedrockRing(Level level, BlockPos eggPos) {
        for (int[] offset : BEDROCK_OFFSETS) {
            if (!level.getBlockState(eggPos.offset(offset[0], offset[1], offset[2])).is(Blocks.BEDROCK)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 这 12 格里**有没有任意一格**是基岩——用来区分「折跃门摆法」和「单纯垫了一块基岩」。
     *
     * <p>返回门规则要求「龙蛋下面只有一块基岩」，而折跃门摆法的环上也是基岩，
     * 用这个方法就能把两种情况分开，避免两条规则又抢同一颗蛋。</p>
     */
    public static boolean hasAnyRingBedrock(Level level, BlockPos eggPos) {
        for (int[] offset : BEDROCK_OFFSETS) {
            if (level.getBlockState(eggPos.offset(offset[0], offset[1], offset[2])).is(Blocks.BEDROCK)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 点到基岩环上的某一格时，反推出环中间那颗龙蛋的位置（没有就返回 null）。
     *
     * <p>为什么需要：玩家站在地板上时眼睛高度（约 1.62 格）正好和环的上层基岩齐平，
     * 射线几乎是先打到上层那 5 格基岩，很难直接点到中间那颗蛋。允许「点环上的基岩」
     * 也算点到蛋，手感才对。</p>
     */
    public static BlockPos eggForRingBlock(Level level, BlockPos hitPos) {
        for (int[] offset : BEDROCK_OFFSETS) {
            BlockPos eggPos = hitPos.offset(-offset[0], -offset[1], -offset[2]);
            if (level.getBlockState(eggPos).is(Blocks.DRAGON_EGG)) {
                return eggPos;
            }
        }
        return null;
    }

    /** 点到的东西本身是龙蛋、或者是围住龙蛋的基岩环时，返回蛋的位置；都不满足返回 null。 */
    public static BlockPos resolveEgg(Level level, BlockPos hitPos) {
        if (level.getBlockState(hitPos).is(Blocks.DRAGON_EGG)) {
            return hitPos;
        }
        if (level.getBlockState(hitPos).is(Blocks.BEDROCK)) {
            return eggForRingBlock(level, hitPos);
        }
        return null;
    }

    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (!FdevoSettings.fdevoEndGateway || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!player.getMainHandItem().is(Items.FLINT_AND_STEEL)) {
            return InteractionResult.PASS;
        }
        BlockPos pos = resolveEgg(level, hit.getBlockPos());
        if (pos == null) {
            return InteractionResult.PASS;
        }
        // 基岩不齐就不动手：既避免误把普通龙蛋点没，也保证「按原版摆放」这条前提。
        if (!hasVanillaBedrockRing(level, pos)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            // 客户端只摆手臂，真正的活儿在服务端。
            return InteractionResult.SUCCESS;
        }

        ServerLevel serverLevel = (ServerLevel) level;
        serverLevel.setBlock(pos, Blocks.END_GATEWAY.defaultBlockState(), 3);
        // 原版折跃门生成时的音效，给一个听觉反馈。
        serverLevel.playSound(null, pos, SoundEvents.END_GATEWAY_SPAWN, SoundSource.BLOCKS, 1.0F, 1.0F);

        FdevoCarpetAddition.LOGGER.info(
                "[fca] end gateway spawned at {} ({})", pos, serverLevel.dimension().identifier());

        return InteractionResult.SUCCESS_SERVER;
    }
}
