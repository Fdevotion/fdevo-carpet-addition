package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.rule.endGateway.EggGatewayStore;
import com.fdevo.carpetaddition.helpers.rule.endGateway.GatewayCooldownAccess;
import com.fdevo.carpetaddition.helpers.rule.endGateway.GatewayKindAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让客户端知道某扇折跃门叫什么名字、该染什么颜色。
 *
 * <p>颜色本身只影响渲染，不能存进方块实体（{@code TheEndGatewayBlockEntity} 的字段是 age / exitPortal /
 * teleportCooldown / exactTeleport，没有颜色）。所以：服务端在生成方块实体 update tag 时把名字和颜色塞进
 * {@code fca_gateway_kind} / {@code fca_gateway_color}，客户端 {@code loadAdditional} 收到后存在
 * {@link GatewayKindAccess} 的字段里，由 {@code TheEndGatewayRendererMixin} 取值染色。</p>
 */
@Mixin(TheEndGatewayBlockEntity.class)
public abstract class TheEndGatewayBlockEntityMixin implements GatewayKindAccess, GatewayCooldownAccess {
    @Unique
    private String fcaGatewayKind;

    @Unique
    private int fcaGatewayColor;

    @Shadow
    private int teleportCooldown;

    @Override
    public int fcaTeleportCooldown() {
        return this.teleportCooldown;
    }

    @Override
    public void fcaSetTeleportCooldown(int value) {
        this.teleportCooldown = value;
    }

    @Override
    public String fcaGatewayKind() {
        return this.fcaGatewayKind;
    }

    @Override
    public int fcaGatewayColor() {
        return this.fcaGatewayColor;
    }

    @Inject(method = "getUpdateTag", at = @At("RETURN"))
    private void fca$writeGatewayKind(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        if (!FdevoSettings.customEndGateway) {
            return;
        }
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = ((BlockEntity) (Object) this).getBlockPos();
        EggGatewayStore.get(serverLevel).gateway(serverLevel.dimension().identifier().toString(), pos)
                .ifPresent(entry -> {
                    CompoundTag tag = cir.getReturnValue();
                    tag.putString(GatewayKindAccess.UPDATE_KEY, entry.name());
                    tag.putInt(GatewayKindAccess.UPDATE_COLOR_KEY, entry.color());
                });
    }

    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void fca$readGatewayKind(ValueInput input, CallbackInfo ci) {
        // 服务端读存档时这两个键不存在，得到 null / 0，不影响原版字段
        this.fcaGatewayKind = input.getString(GatewayKindAccess.UPDATE_KEY).orElse(null);
        this.fcaGatewayColor = input.getInt(GatewayKindAccess.UPDATE_COLOR_KEY).orElse(0);
    }
}
