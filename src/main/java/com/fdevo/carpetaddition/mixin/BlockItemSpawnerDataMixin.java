package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.silkTouchSpawner.SilkTouchSpawnerHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让「精准采集掉出来的刷怪笼」能被普通玩家放回去时保留怪物数据。
 *
 * <p>原版 {@code BlockItem#updateCustomBlockEntityTag} 对刷怪笼做了权限限制：
 * {@code BlockEntityTypes.OP_ONLY_CUSTOM_DATA} 里有 {@code MOB_SPAWNER}，
 * 而 {@code Player#canUseGameMasterBlocks()} 要求「创造模式 + 管理员权限」，
 * 所以生存玩家把带 {@code minecraft:block_entity_data} 的刷怪笼放下去时，
 * 方块实体数据会被直接丢掉（变成一只空的刷怪笼）。
 *
 * <p>这里只接管「刷怪笼 + 本规则开启 + 玩家没有管理员权限」这一种情况：
 * 自己把方块实体数据写进刚放下的刷怪笼，其余一律交还原版。
 */
@Mixin(BlockItem.class)
public abstract class BlockItemSpawnerDataMixin {

    @Inject(method = "updateCustomBlockEntityTag", at = @At("HEAD"), cancellable = true)
    private static void fca$allowSurvivalSpawnerData(Level level, Player player, BlockPos pos, ItemStack stack,
                                                     CallbackInfoReturnable<Boolean> cir) {
        if (!SilkTouchSpawnerHelper.enabled() || level.isClientSide()) {
            return;
        }
        TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null || data.type() != BlockEntityTypes.MOB_SPAWNER) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof SpawnerBlockEntity)) {
            return;
        }
        // 有管理员权限（创造 + 权限）时原版本来就会写，交还原版。
        if (player != null && player.canUseGameMasterBlocks()) {
            return;
        }
        if (data.loadInto(blockEntity, level.registryAccess())) {
            cir.setReturnValue(true);
        }
    }
}
