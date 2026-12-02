package com.fdevo.carpetaddition.helpers.rule.dyedTerracotta;

import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.HashMap;
import java.util.Map;

/**
 * 「染料陶瓦」的右键那一半：拿染料直接右键地上的普通陶瓦，就地染色。
 *
 * <p>合成那一半在 {@link DyedTerracottaRecipes}（一个按规则开关动态挂载/卸载的数据包）。</p>
 *
 * <p>26.3 把 16 种颜色的方块收进了 {@code ColorCollection}（{@code Items.DYE}、{@code Blocks.DYED_TERRACOTTA}
 * 都是 {@code ColorCollection<T>}，用 {@code pick(DyeColor)} 取），所以这里不需要写 16 条 if：遍历
 * {@link DyeColor#values()}，用 {@code Items.DYE.pick(color)} 建一张「染料物品 → 颜色」表即可。</p>
 */
public final class DyedTerracottaHelper {

    private static final Map<Item, DyeColor> DYE_COLORS = buildDyeColors();

    private DyedTerracottaHelper() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(DyedTerracottaHelper::onUseBlock);
    }

    private static Map<Item, DyeColor> buildDyeColors() {
        Map<Item, DyeColor> colors = new HashMap<>();
        for (DyeColor color : DyeColor.values()) {
            colors.put(Items.DYE.pick(color), color);
        }
        return Map.copyOf(colors);
    }

    private static InteractionResult onUseBlock(
            Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (!FdevoSettings.dyedTerracotta) {
            return InteractionResult.PASS;
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        DyeColor color = DYE_COLORS.get(player.getMainHandItem().getItem());
        if (color == null) {
            return InteractionResult.PASS;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.TERRACOTTA)
                && !Blocks.DYED_TERRACOTTA.asList().contains(state.getBlock())) {
            return InteractionResult.PASS;
        }

        Block target = Blocks.DYED_TERRACOTTA.pick(color);
        if (state.is(target)) {
            // 已经是这个颜色了，别白吃玩家一个染料。
            return InteractionResult.PASS;
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        serverLevel.setBlock(pos, target.defaultBlockState(), 3, 512);
        serverLevel.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) {
            player.getMainHandItem().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
