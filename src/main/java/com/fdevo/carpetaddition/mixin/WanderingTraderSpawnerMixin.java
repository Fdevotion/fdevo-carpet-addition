package com.fdevo.carpetaddition.mixin;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTraderSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 「一个世界同时只留一个游商」：配合 {@link WanderingTraderDespawnMixin} 用。
 *
 * <p>原版刷新器 {@code WanderingTraderSpawner#spawn} 并不看世界上已经有没有游商——它只按
 * 倒计时和概率刷。所以一旦有一只被命名、永远不走的游商，原版还会继续刷新的，越刷越多。</p>
 *
 * <p>规则开着时，刷之前先看这个维度里有没有活着的游商：有就不刷，没有才照原版流程刷。
 * 要拿到「新游商」就把旧的杀掉（或者把名字去了让它自然消失）。</p>
 */
@Mixin(WanderingTraderSpawner.class)
public abstract class WanderingTraderSpawnerMixin {

    @Inject(method = "spawn", at = @At("HEAD"), cancellable = true)
    private void fca$spawnOnlyWhenNoneAlive(ServerLevel level, CallbackInfoReturnable<Boolean> cir) {
        if (!FdevoSettings.persistentNamedTrader) {
            return;
        }
        boolean anyAlive = !level
                .getEntities(EntityTypes.WANDERING_TRADER, WanderingTrader::isAlive)
                .isEmpty();
        if (anyAlive) {
            cir.setReturnValue(false);
        }
    }
}
