package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.rule.betterStripping.BetterStrippingHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 更好的去皮与雕刻：原版 {@code BlockItem#place} 成功放置后，按副手物品把刚放下的方块换掉。
 *
 * <ul>
 *   <li>副手是斧头（{@code minecraft:axes} 标签）+ 放的是原木/木头 → 换成对应的去皮方块；</li>
 *   <li>副手是剪刀 + 放的是南瓜 → 换成雕刻南瓜（朝向按玩家水平朝向，和原版放雕刻南瓜一致）。</li>
 * </ul>
 *
 * <p>只在服务端做（{@code ServerLevel} 判断），位置直接用 {@code context.getClickedPos()}——
 * 原版放方块用的就是这个位置。</p>
 */
@Mixin(BlockItem.class)
public class BlockItemPlaceMixin {

    @Inject(method = "place", at = @At("RETURN"))
    private void fca$transformPlacedBlock(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!FdevoSettings.betterStripping) {
            return;
        }
        if (!cir.getReturnValue().consumesAction()) {
            return;
        }
        Player player = context.getPlayer();
        if (player == null) {
            return;
        }
        if (!(context.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = context.getClickedPos();
        BlockState placed = serverLevel.getBlockState(pos);
        ItemStack offhand = player.getOffhandItem();
        if (placed.is(BlockTags.LOGS) && offhand.is(ItemTags.AXES)) {
            BetterStrippingHelper.strip(serverLevel, pos, placed);
        } else if (placed.is(Blocks.PUMPKIN) && offhand.is(Items.SHEARS)) {
            BetterStrippingHelper.carve(serverLevel, pos, player);
        }
    }
}
