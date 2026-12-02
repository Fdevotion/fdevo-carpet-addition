package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.fixedVault.FixedVaultLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * 固定宝库产出。
 *
 * <p>宝库开锁时走两条路：{@code resolveItemsToEject}（真正弹出来的奖励）和
 * {@code getRandomDisplayItemFromLootTable}（没解锁时外面循环展示的预览）。
 * 两条都从同一张奖励表随机，所以都要拦——只拦奖励会出现「预览还是随机的」的假象。</p>
 *
 * <p>用 {@code targets} 字符串指向内部类，避免在编译期直接引用
 * {@code VaultBlockEntity$Server}（它是 private 静态嵌套实现的一部分）。</p>
 */
@Mixin(targets = "net.minecraft.world.level.block.entity.vault.VaultBlockEntity$Server")
public abstract class VaultBlockEntityMixin {

    @Inject(method = "resolveItemsToEject", at = @At("RETURN"), cancellable = true)
    private static void fca$fixedVaultReward(ServerLevel level, VaultConfig config, BlockPos pos,
                                             Player player, ItemInstance key,
                                             CallbackInfoReturnable<List<ItemStack>> cir) {
        if (FixedVaultLoot.active()) {
            cir.setReturnValue(FixedVaultLoot.ejectList());
        }
    }

    @Inject(method = "getRandomDisplayItemFromLootTable", at = @At("RETURN"), cancellable = true)
    private static void fca$fixedVaultDisplay(ServerLevel level, BlockPos pos,
                                              ResourceKey<LootTable> lootTable,
                                              CallbackInfoReturnable<ItemStack> cir) {
        if (FixedVaultLoot.active()) {
            cir.setReturnValue(FixedVaultLoot.displayItem());
        }
    }
}
