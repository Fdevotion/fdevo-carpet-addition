package com.fdevo.carpetaddition.helpers.rule.exitPortal;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.rule.endGateway.EggGatewayStore;
import com.fdevo.carpetaddition.helpers.rule.endGateway.EndGatewayHelper;
import com.fdevo.carpetaddition.mixin.EnderDragonFightAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.phys.BlockHitResult;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;

/**
 * 可生成的返回传送门：基岩上放一个龙蛋，拿打火石右键龙蛋，就在这块基岩的位置生成末地主岛那样的
 * 返回传送门（基岩环 + 末地石台座 + 末地传送门方块）。
 *
 * <p>为什么能做到「和主岛一样」：主岛那座传送门是 {@code EndPodiumFeature} 放出来的，而末影龙被击杀时
 * 服务端也是调 {@code EnderDragonFight#spawnExitPortal(true)} 重建它。这里做两件事——</p>
 * <ol>
 *   <li>把这一格的基岩坐标记成 {@code EnderDragonFight#exitPortalLocation}（关卡存档会一起保存）；</li>
 *   <li>直接调 {@code spawnExitPortal(true)}，由原版逻辑铺基岩、末地石和传送门方块。</li>
 * </ol>
 *
 * <p>坐标记进去之后，原版的「放 4 个末影水晶复活末影龙」就认这座新传送门了，
 * 因为 {@code EnderDragonFight#tryRespawn()} 是以 {@code exitPortalLocation} 为中心找水晶的。</p>
 *
 * <p>不在末地（拿不到 dragon fight）时退化成只放结构：位置没法登记，复活逻辑也就不会用它。</p>
 */
public final class ExitPortalHelper {

    /**
     * 挂 Fabric 的右键事件。用事件而不是给 {@code DragonEggBlock} 加 mixin：龙蛋的
     * {@code useWithoutItem} 只管「传送走」，我们只关心「打火石点它」，事件层足够。
     */
    public static void register() {
        UseBlockCallback.EVENT.register(ExitPortalHelper::onUseBlock);
    }

    private ExitPortalHelper() {
    }

    /**
     * 右键方块的回调：打火石 + 龙蛋 + 下面是基岩才动手。
     */
    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (!FdevoSettings.exitPortal) {
            return InteractionResult.PASS;
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!player.getMainHandItem().is(Items.FLINT_AND_STEEL)) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        if (!level.getBlockState(pos).is(Blocks.DRAGON_EGG)) {
            return InteractionResult.PASS;
        }
        // 命名龙蛋让给「龙蛋折跃门」规则。
        //
        // 折跃门的原版摆法里，龙蛋正下方那格本来就是基岩 —— 也就是说下面那条「基岩上的龙蛋」
        // 判据在折跃门场景里同样成立。两条规则都开着时，如果这里不主动让路，
        // 命名龙蛋会被抢先铺成返回传送门（曾经就是这个 bug）。判名字只认放置时记进存档的那颗蛋。
        if (FdevoSettings.customEndGateway && level instanceof ServerLevel serverLevel
                && EggGatewayStore.get(serverLevel)
                        .eggName(serverLevel.dimension().identifier().toString(), pos) != null) {
            return InteractionResult.PASS;
        }
        BlockPos bedrock = pos.below();
        if (!level.getBlockState(bedrock).is(Blocks.BEDROCK)) {
            return InteractionResult.PASS;
        }
        // 「龙蛋下面只有一个基岩」才算返回门：折跃门摆法里环上那 12 格也是基岩，
        // 只要周围动过一块基岩，就说明摆的是折跃门，交给折跃门规则去处理。
        if (EndGatewayHelper.hasAnyRingBedrock(level, pos)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            // 客户端只摆手臂，真正的活儿在服务端。
            return InteractionResult.SUCCESS;
        }

        ServerLevel serverLevel = (ServerLevel) level;
        EnderDragonFight fight = serverLevel.getDragonFight();
        if (fight != null) {
            EnderDragonFightAccessor accessor = (EnderDragonFightAccessor) fight;
            accessor.fca$setExitPortalLocation(bedrock);
            accessor.fca$spawnExitPortal(true);
        } else {
            new EndPodiumFeature(true).place(
                    serverLevel,
                    serverLevel.getChunkSource().getGenerator(),
                    serverLevel.getRandom(),
                    bedrock
            );
        }

        // 不扣耐久：这一步是「拿打火石当点火器」，不是真点火，没必要消耗工具。

        FdevoCarpetAddition.LOGGER.info(
                "[fca] exit portal placed at {} ({})", bedrock, serverLevel.dimension().identifier());

        return InteractionResult.SUCCESS_SERVER;
    }
}
