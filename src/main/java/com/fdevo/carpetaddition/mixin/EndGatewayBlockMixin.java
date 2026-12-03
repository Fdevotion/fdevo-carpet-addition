package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.rule.endGateway.GatewayCooldownAccess;
import com.fdevo.carpetaddition.helpers.rule.endGateway.GatewayItemMirrorHelper;
import com.fdevo.carpetaddition.helpers.rule.endGateway.GatewayPlayerCooldownHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndGatewayBlock;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 折跃门掉落物的出口面。
 *
 * <p>原版在 {@code entityInside} 里只是把实体标成「在传送门里」
 * （{@code setAsInsidePortal}），真正的位置由 {@code getPortalDestination} 算，
 * 而它永远算到目标方块底边中心。掉落物下沉接近 1 格/刻，经常一穿而过来不及累积传送时间，
 * 所以这里在 {@code entityInside} 的最前面直接接管：能按镜像规则搬走就整段取消原版逻辑，
 * 搬不动（不是掉落物、门在冷却、没连出口、掉落物静止）就原样放行。</p>
 */
@Mixin(EndGatewayBlock.class)
public abstract class EndGatewayBlockMixin {

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void fca$mirrorItemExit(BlockState state, Level level, BlockPos pos, Entity entity,
                                    InsideBlockEffectApplier effectApplier, boolean insideBlock,
                                    CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // 「折跃门玩家传送冷却」打开后：方块自己的冷却不再拦任何人——
        // 冷却只记在玩家身上，生物 / 掉落物 / 末影珍珠随便穿。
        if (FdevoSettings.endGatewayPlayerCooldown
                && level.getBlockEntity(pos) instanceof TheEndGatewayBlockEntity gatewayEntity
                && gatewayEntity instanceof GatewayCooldownAccess access
                && access.fcaTeleportCooldown() > 0) {
            access.fcaSetTeleportCooldown(0);
        }
        // 玩家冷却：只在「再进一次」时拦，第一次进入照常交给原版传送。
        if (entity instanceof ServerPlayer player) {
            if (GatewayPlayerCooldownHelper.isBlocked(serverLevel, player)) {
                ci.cancel();
                return;
            }
            GatewayPlayerCooldownHelper.markEntry(serverLevel, player);
            return;
        }
        if (level.getBlockEntity(pos) instanceof TheEndGatewayBlockEntity gateway
                && GatewayItemMirrorHelper.tryMirror(serverLevel, pos, state, gateway, entity)) {
            ci.cancel();
        }
    }
}
