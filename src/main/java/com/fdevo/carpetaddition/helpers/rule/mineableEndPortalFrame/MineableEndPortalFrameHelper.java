package com.fdevo.carpetaddition.helpers.rule.mineableEndPortalFrame;

import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 「末地传送门框架可挖掘」规则的行为出口。
 *
 * <p>原版 {@code end_portal_frame} 的硬度是 -1（{@code BlockBehaviour.Properties#strength(-1.0F, ...)}），
 * 硬度为 -1 时 {@code BlockStateBase#getDestroyProgress} 直接返回 0，客户端连进度条都不涨，
 * 所以「能挖」这件事做不到「用事件拦一下」——必须在 {@code getDestroySpeed} 这层换掉返回值。
 * 见 {@code com.fdevo.carpetaddition.mixin.BlockStateBaseMixin}。</p>
 *
 * <p>「挖了掉什么」则是另一回事：{@code end_portal_frame} 在原版没有掉落表（break 就是消失），
 * 所以这里在玩家成功破坏之后补一个掉落。用 Fabric 的 {@code PlayerBlockBreakEvents.AFTER}
 * 而不是再开一个 mixin，保证只在「玩家挖掉」时掉，爆炸/活塞/setblock 都不掉。</p>
 */
public final class MineableEndPortalFrameHelper {

    /** 黑曜石的硬度，即 {@code Blocks.OBSIDIAN} 的 destroyTime。 */
    public static final float OBSIDIAN_HARDNESS = 50.0F;

    private MineableEndPortalFrameHelper() {
    }

    public static boolean enabled() {
        return FdevoSettings.mineableEndPortalFrame;
    }

    /** 由 {@code FdevoCarpetAddition#onInitialize} 调用一次。 */
    public static void register() {
        PlayerBlockBreakEvents.AFTER.register(
                (level, player, pos, state, blockEntity) -> onBlockBroken(level, player, pos, state));
    }

    private static void onBlockBroken(Level level, Player player, BlockPos pos, BlockState state) {
        if (!enabled() || state.getBlock() != Blocks.END_PORTAL_FRAME) {
            return;
        }
        // 原版创造模式破坏方块不掉落，这里保持一致（要摆回去直接拿方块就行）。
        if (player.isCreative()) {
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            Block.popResource(serverLevel, pos, new ItemStack(Items.END_PORTAL_FRAME));
        }
    }
}
