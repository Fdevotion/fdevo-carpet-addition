package com.fdevo.carpetaddition.mixin.client;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.rule.endGateway.GatewayKindAccess;
import net.minecraft.client.renderer.blockentity.TheEndGatewayRenderer;
import net.minecraft.client.renderer.blockentity.state.EndGatewayRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 把自定义折跃门的光柱从原版紫色改成这扇门自己的颜色（由龙蛋名字算出来）。
 *
 * <p>26.3 的光柱颜色是渲染状态里的一个 int：{@code TheEndGatewayRenderer#extractRenderState} 会写
 * {@code EndGatewayRenderState#color}（原版在生成动画期间用品红 {@code DyeColor.MAGENTA}，平时用紫色
 * {@code DyeColor.PURPLE}），{@code submit} 再把它传给 {@code BeaconRenderer.submitBeaconBeam} 当作染色。
 * 所以只要在渲染状态生成完之后改这个字段，光柱就变成这扇门的颜色，不用自己写光柱渲染。</p>
 *
 * <p>亮灭节奏完全交还原版：门刚生成那 200 tick 会有一根通到建筑高度的光柱，之后每次有东西穿门，
 * 冷却的 40 tick 里会闪一下（{@code isCoolingDown}）。我们只改颜色，不碰 {@code height} / {@code scale}，
 * 也不加任何常亮效果。</p>
 */
@Mixin(TheEndGatewayRenderer.class)
public abstract class TheEndGatewayRendererMixin {

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/level/block/entity/TheEndGatewayBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/EndGatewayRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
            at = @At("TAIL"))
    private void fca$tintBeam(TheEndGatewayBlockEntity gateway, EndGatewayRenderState state, float partialTick,
                              Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay, CallbackInfo ci) {
        if (!FdevoSettings.customEndGateway) {
            return;
        }
        int color = ((GatewayKindAccess) gateway).fcaGatewayColor();
        if (color == 0) {
            // 普通折跃门：update tag 里没有颜色，保持原版紫色。
            return;
        }
        state.color = color;
    }
}
