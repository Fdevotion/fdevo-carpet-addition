package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.helpers.rule.endGateway.CustomEndGatewayHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 龙蛋的两处记录：摆下去的时候记名字，被挖掉的时候清档案。
 *
 * <p>选 {@code Block#setPlacedBy} 而不是 {@code BlockItem#place}：前者拿到的是
 * 「已经落地的那一格」，所以玩家垫着方块往下放（龙蛋会重定位）时记的也是真实坐标。</p>
 */
@Mixin(Block.class)
public abstract class DragonEggHooksMixin {

    @Inject(method = "setPlacedBy", at = @At("TAIL"))
    private void fca$rememberNamedEgg(Level level, BlockPos pos, BlockState state, LivingEntity placer,
                                      ItemStack stack, CallbackInfo ci) {
        if (!state.is(Blocks.DRAGON_EGG)) {
            return;
        }
        CustomEndGatewayHelper.rememberEgg(level, pos, stack);
    }

    @Inject(method = "playerWillDestroy", at = @At("HEAD"))
    private void fca$forgetBlockRecord(Level level, BlockPos pos, BlockState state, Player player,
                                       CallbackInfoReturnable<BlockState> cir) {
        if (!state.is(Blocks.DRAGON_EGG) && !state.is(Blocks.END_GATEWAY)) {
            return;
        }
        CustomEndGatewayHelper.forgetBlock(level, pos);
    }
}
