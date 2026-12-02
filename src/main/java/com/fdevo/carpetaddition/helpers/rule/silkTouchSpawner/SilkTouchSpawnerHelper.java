package com.fdevo.carpetaddition.helpers.rule.silkTouchSpawner;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 精准采集刷怪笼：挖掉刷怪笼时把方块实体里的生物数据存进物品，掉出一整个刷怪笼。
 *
 * <p>原版刷怪笼的掉落表是空的，挖掉之后方块实体也跟着销毁，所以这里必须在
 * {@code Block#playerDestroy} 的 HEAD（方块实体还没被移除）把数据读出来：</p>
 * <ol>
 *   <li>{@link BlockEntity#saveCustomOnly} 拿到方块实体的自定义数据（{@code SpawnData} /
 *       {@code SpawnPotentials} / 刷怪延迟等，不带 id、坐标这类元信息）；</li>
 *   <li>塞进刷怪笼物品的 {@code minecraft:block_entity_data} 组件（{@link TypedEntityData}）；</li>
 *   <li>用 {@link Block#popResource} 掉出这一格。</li>
 * </ol>
 *
 * <p>放回去时，原版 {@code BlockItem#updateCustomBlockEntityTag} 因为刷怪笼属于
 * {@code BlockEntityTypes.OP_ONLY_CUSTOM_DATA}，会要求「创造模式 + 管理员权限」才写数据，
 * 生存玩家放下去会变成空刷怪笼；所以另有 {@code BlockItemSpawnerDataMixin} 在本规则开启时
 * 接管这一步。创造模式不掉（与原版一致），工具没有精准采集也不掉。</p>
 */
public final class SilkTouchSpawnerHelper {

    private SilkTouchSpawnerHelper() {
    }

    public static boolean enabled() {
        return FdevoSettings.silkTouchSpawner;
    }

    /**
     * 工具身上有没有精准采集。
     *
     * <p>26.3 起附魔是数据驱动的，{@code EnchantmentHelper} 不再提供 {@code hasSilkTouch}，
     * 只能自己遍历 {@code ItemEnchantments#keySet()} 比对 {@link Enchantments#SILK_TOUCH}。</p>
     */
    public static boolean hasSilkTouch(ItemStack tool) {
        if (tool == null || tool.isEmpty()) {
            return false;
        }
        ItemEnchantments enchantments = tool.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return false;
        }
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.is(Enchantments.SILK_TOUCH)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 挖掉刷怪笼时的处理：满足条件就掉出一个带生物数据的刷怪笼并返回 {@code true}。
     *
     * @return 是否掉出了刷怪笼
     */
    public static boolean dropSpawnerWithData(ServerLevel level,
                                              ServerPlayer player,
                                              BlockPos pos,
                                              BlockState state,
                                              BlockEntity blockEntity,
                                              ItemStack tool) {
        if (!enabled()) {
            return false;
        }
        if (level == null || player == null || pos == null || state == null) {
            return false;
        }
        if (state.getBlock() != Blocks.SPAWNER) {
            return false;
        }
        if (!(blockEntity instanceof SpawnerBlockEntity spawner)) {
            return false;
        }
        // 创造模式挖刷怪笼原版就不掉东西，这里保持一致
        if (player.isCreative()) {
            return false;
        }
        if (!hasSilkTouch(tool)) {
            return false;
        }
        // 跟原版「工具掉率」一致：不是刷怪笼的合适工具（镐）就不掉
        if (!tool.isCorrectToolForDrops(state)) {
            return false;
        }

        CompoundTag spawnerData = spawner.saveCustomOnly(level.registryAccess());

        ItemStack drop = new ItemStack(Items.SPAWNER);
        drop.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(spawner.getType(), spawnerData));
        Block.popResource(level, pos, drop);
        return true;
    }
}
