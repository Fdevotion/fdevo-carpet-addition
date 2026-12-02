package com.fdevo.carpetaddition.helpers.rule.betterStripping;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

/**
 * 更好的去皮与雕刻：原木「放下」的瞬间变成去皮原木，南瓜「放下」的瞬间变成雕刻南瓜。
 *
 * <p>方块位置由原版 {@code BlockItem#place} 决定（面朝向、替换、音效都由原版做），
 * 这里只在放好之后把方块换成另一块，因此不会和放置规则打架。</p>
 */
public final class BetterStrippingHelper {

    private BetterStrippingHelper() {
    }

    /** 把 {@code minecraft:oak_log} 这种换成 {@code minecraft:stripped_oak_log}；没有对应方块就返回 null。 */
    public static @Nullable Block strippedOf(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        if (id == null) {
            return null;
        }
        Identifier strippedId = Identifier.fromNamespaceAndPath(id.getNamespace(), "stripped_" + id.getPath());
        Block stripped = BuiltInRegistries.BLOCK.getOptional(strippedId).orElse(null);
        return stripped == Blocks.AIR ? null : stripped;
    }

    public static boolean strip(ServerLevel level, BlockPos pos, BlockState oldState) {
        Block stripped = strippedOf(oldState.getBlock());
        if (stripped == null) {
            return false;
        }
        BlockState newState = copyProperties(oldState, stripped.defaultBlockState());
        level.setBlock(pos, newState, 3, 512);
        level.playSound(null, pos, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    public static boolean carve(ServerLevel level, BlockPos pos, Player player) {
        BlockState carved = Blocks.CARVED_PUMPKIN.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, player.getDirection().getOpposite());
        level.setBlock(pos, carved, 3, 512);
        level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    private static <T extends Comparable<T>> BlockState copyProperty(BlockState target, Property<T> property, BlockState source) {
        return target.setValue(property, source.getValue(property));
    }

    /** 把旧方块里同名的属性（典型是原木的 `axis`）搬到新方块上。 */
    private static BlockState copyProperties(BlockState from, BlockState to) {
        BlockState result = to;
        for (Property<?> property : from.getProperties()) {
            if (result.hasProperty(property)) {
                result = copyProperty(result, property, from);
            }
        }
        return result;
    }
}
