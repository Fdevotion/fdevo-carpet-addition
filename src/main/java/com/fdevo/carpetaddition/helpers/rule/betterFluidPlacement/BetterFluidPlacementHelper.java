package com.fdevo.carpetaddition.helpers.rule.betterFluidPlacement;

import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 更好的放置流体：副手「冰」+ 主手「水桶」放水，副手「岩浆块」+ 主手「岩浆桶」放岩浆。
 *
 * <p>桶不消耗，副手的冰 / 岩浆块各消耗一个。</p>
 *
 * <p>实现上不调用 {@link ItemStack#use}——那条路会把「换桶」这件事写成返回值
 * （{@code InteractionResult.SUCCESS.heldItemTransformedTo(空桶)}），由调用方去改主手，
 * 我们绕开调用方就很容易把桶弄丢。这里改成只借原版的
 * {@link BucketItem#emptyContents}（真正放流体、放音效的那一步），主手从头到尾不动。</p>
 *
 * <p>只在服务端执行（客户端返回 {@code PASS} 不预测），否则会放两次。</p>
 */
public final class BetterFluidPlacementHelper {

    /** 原版方块交互距离（生存模式 4.5 格）。 */
    private static final double REACH = 4.5D;

    private BetterFluidPlacementHelper() {
    }

    public static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!FdevoSettings.betterFluidPlacement) {
                return InteractionResult.PASS;
            }
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            ItemStack main = player.getMainHandItem();
            ItemStack offhand = player.getOffhandItem();
            boolean water = main.is(Items.WATER_BUCKET) && offhand.is(Items.ICE);
            boolean lava = main.is(Items.LAVA_BUCKET) && offhand.is(Items.MAGMA_BLOCK);
            if (!water && !lava) {
                return InteractionResult.PASS;
            }
            if (world.isClientSide()) {
                // 交给服务端做，客户端不预测（预测会让水/岩浆放两遍）。
                return InteractionResult.PASS;
            }
            if (!(main.getItem() instanceof BucketItem bucket)) {
                return InteractionResult.PASS;
            }

            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
            BlockHitResult hit = world.clip(
                    new ClipContext(eye, end, ClipContext.Block.OUTLINE, bucket.getFluidContext(), player));
            if (hit.getType() != HitResult.Type.BLOCK) {
                return InteractionResult.PASS;
            }
            BlockPos hitPos = hit.getBlockPos();
            BlockState hitState = world.getBlockState(hitPos);
            // 原版这里有个特例：水桶对着「可含水方块」是把水灌进去，而不是放在相邻格。
            BlockPos placePos = hitState.getBlock() instanceof LiquidBlockContainer && bucket.getContent() == Fluids.WATER
                    ? hitPos
                    : hitPos.relative(hit.getDirection());
            if (!world.mayInteract(player, hitPos) || !player.mayUseItemAt(placePos, hit.getDirection(), main)) {
                return InteractionResult.PASS;
            }
            if (!bucket.emptyContents(player, world, placePos, hit)) {
                return InteractionResult.PASS;
            }
            if (!player.getAbilities().instabuild) {
                offhand.shrink(1);
            }
            return InteractionResult.SUCCESS_SERVER;
        });
    }
}
