package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.customizedEndPortal.CustomizedEndPortalHelper;
import com.fdevo.carpetaddition.helpers.rule.endGateway.MineableEndGatewayHelper;
import com.fdevo.carpetaddition.helpers.rule.mineableEndPortalFrame.MineableEndPortalFrameHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 给「原本硬度 -1（不可破坏）」的方块按规则换上黑曜石硬度。
 *
 * <p>为什么改 {@code getDestroySpeed} 而不是 {@code getDestroyProgress}：后者在硬度为 -1 时
 * 立刻返回 0，而 {@code getDestroyProgress} 正是用 {@code getDestroySpeed} 的值算效果的，
 * 在 {@code getDestroySpeed} 这一层替换，客户端进度条、服务端校验、挖掘耗时全都自然一致，
 * 不用自己重算「工具对不对、效率多少」那套公式。</p>
 *
 * <p>这个 mixin 是两个规则共用的，所以不放在某条规则的 helper 包下，而是统一在 {@code mixin} 包。
 * 目标类是 {@code BlockStateBase}（方块状态），不是 {@code Block}：同一个 Block 的单例被
 * 所有维度共享，改它的字段要重启才生效，而方块状态的方法每次调用都走一遍。</p>
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {

    @Shadow
    public abstract Block getBlock();

    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void fca$customHardness(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        Block block = this.getBlock();
        if (block == Blocks.END_PORTAL_FRAME && MineableEndPortalFrameHelper.enabled()) {
            cir.setReturnValue(MineableEndPortalFrameHelper.OBSIDIAN_HARDNESS);
        } else if (block == Blocks.END_PORTAL && CustomizedEndPortalHelper.enabled()) {
            cir.setReturnValue(CustomizedEndPortalHelper.OBSIDIAN_HARDNESS);
        } else if (block == Blocks.END_GATEWAY && MineableEndGatewayHelper.enabled()) {
            cir.setReturnValue(MineableEndGatewayHelper.OBSIDIAN_HARDNESS);
        }
    }

    /**
     * 「末地折跃门只能用镐子挖」：手里不是镐子时进度直接是 0。
     *
     * <p>{@code getDestroySpeed} 拿不到玩家，所以工具判定只能放在这一层。</p>
     */
    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void fca$requirePickaxeForGateway(Player player, net.minecraft.world.level.BlockGetter level,
                                               BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (player == null || !MineableEndGatewayHelper.enabled()) {
            return;
        }
        if (this.getBlock() != Blocks.END_GATEWAY) {
            return;
        }
        if (!player.getMainHandItem().is(ItemTags.PICKAXES)) {
            cir.setReturnValue(0.0F);
        }
    }
}
