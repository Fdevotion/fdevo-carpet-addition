package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.rule.shulkerPickup.ShulkerPickupHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 方块掉落物直接进物品栏：拦 {@code ServerLevel#addFreshEntity}，把挖方块时新生成的物品实体收走。
 *
 * <p>只处理「当前这条线程正在挖方块」的窗口（由 {@link MinedDropPickupMixin} 打开），所以爆炸、
 * 漏斗传送、生物死亡、投掷物落地、命令生成的物品实体都不受影响。</p>
 *
 * <p>收的顺序见 {@link ShulkerPickupHelper#store}；一摞只收进去一部分时，剩下的仍然作为物品实体
 * 正常生成，不会凭空消失。</p>
 */
@Mixin(ServerLevel.class)
public class DropsToInventoryMixin {

    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void fca$divertBlockDrops(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!FdevoSettings.shulkerPickup || !(entity instanceof ItemEntity itemEntity)) {
            return;
        }
        ServerPlayer player = ShulkerPickupHelper.breakingPlayer();
        if (player == null) {
            return;
        }
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) {
            return;
        }
        ItemStack leftover = ShulkerPickupHelper.store(player.getInventory(), stack);
        if (leftover.isEmpty()) {
            // 全部收进背包/潜影盒：不再生成物品实体
            cir.setReturnValue(true);
        } else {
            // 收了一部分：剩下的照常落地
            itemEntity.setItem(leftover);
        }
    }
}
