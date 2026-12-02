package com.fdevo.carpetaddition.helpers.rule.endGateway;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;

/**
 * 光柱点缀：每扇自定义门在光柱亮着的时候，撒自己颜色的粉尘（颜色由名字算出来），
 * 在门上方竖着摞 6 格，每 2 tick 转一点角度；顶端偶尔补一颗末地烛火星。
 *
 * <p>光柱本体（原版那道紫色光束）由客户端 {@code TheEndGatewayRendererMixin} 改
 * {@code EndGatewayRenderState#color} 染成这个名字的颜色；这里的粉尘是服务端算的，
 * 没装模组的客户端也能看到颜色。</p>
 *
 * <p>亮灭跟原版光柱对齐：只有门刚生成（{@code isSpawning()}，200 tick）或
 * 每次有东西穿门后的冷却（{@code isCoolingDown()}，40 tick）才撒，
 * 平时门看起来和原版折跃门一样，只有传送那一瞬间才闪一下颜色。</p>
 */
public final class EggGatewayBeam {

    private static final int COLUMN_HEIGHT = 6;
    private static final double RADIUS = 0.32;
    private static final double STEP = 0.85;

    private EggGatewayBeam() {
    }

    public static void tick(ServerLevel level, BlockPos pos) {
        if (!CustomEndGatewayHelper.enabled()) {
            return;
        }
        long time = level.getGameTime();
        if ((time & 1L) != 0L) {
            return;
        }
        // 只在原版光柱亮着的时候跟着撒，静止时不打扰
        net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
        boolean active = be instanceof TheEndGatewayBlockEntity g && (g.isSpawning() || g.isCoolingDown());
        if (!active) {
            return;
        }
        EggGatewayStore.GatewayEntry entry = EggGatewayStore.get(level)
                .gateway(level.dimension().identifier().toString(), pos)
                .orElse(null);
        if (entry == null) {
            return;
        }

        DustParticleOptions dust = new DustParticleOptions(entry.color(), 1.0F);
        double centerX = pos.getX() + 0.5;
        double centerZ = pos.getZ() + 0.5;
        for (int i = 0; i < COLUMN_HEIGHT; i++) {
            double angle = time * 0.22 + i * 1.05;
            double x = centerX + Math.cos(angle) * RADIUS;
            double z = centerZ + Math.sin(angle) * RADIUS;
            double y = pos.getY() + 0.15 + i * STEP;
            level.sendParticles(dust, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (time % 10L == 0L) {
            level.sendParticles(ParticleTypes.END_ROD, centerX, pos.getY() + COLUMN_HEIGHT - 0.4, centerZ,
                    1, 0.12, 0.12, 0.12, 0.0);
        }
    }
}
