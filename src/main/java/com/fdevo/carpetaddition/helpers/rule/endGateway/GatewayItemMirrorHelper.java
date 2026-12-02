package com.fdevo.carpetaddition.helpers.rule.endGateway;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 折跃门镜像传送：从折跃门 A 的某个面进去，就从目标折跃门 B 的「对面」出来
 * ——上面进下面出、左边进右边出，六个面一样。
 *
 * <p>原版 {@code EndGatewayBlock#getPortalDestination} 永远返回目标折跃门方块
 * 「底边中心」（{@code TheEndGatewayBlockEntity#getPortalPosition} 里的
 * {@code Vec3.atBottomCenterOf(exitPortal)}），也就是不管从哪儿进，出来都是在下面。</p>
 *
 * <p>这个规则只处理掉落物和玩家（{@link ItemEntity} / {@link ServerPlayer}）：
 * 一旦碰到门面就立刻算出出口方向并搬过去，搬完把实体的「上一刻位置」对齐到新位置
 * （{@code setOldPosAndRot}），客户端因此不会把它画成先钻过入口方块、再在出口出现的那条轨迹；
 * 动量原样保留，所以从侧面丢进去的东西会带着原来的速度和方向从对面穿出去。</p>
 *
 * <p>为什么不走原版的 {@code setAsInsidePortal} 传送流程：折跃门的传送是靠
 * 「站在方块里累积时间」触发的，掉落物下沉速度接近 1 格/刻，经常一穿而过来不及触发；
 * 而且那样拿不到出口面的控制权。所以这里在 {@code EndGatewayBlock#entityInside}
 * 的第一时间直接搬走，并给门和实体都上原版同款冷却，避免它在密集折跃门之间来回弹。</p>
 */
public final class GatewayItemMirrorHelper {

    /**
     * 出口离目标方块中心的距离。
     *
     * <p>方块半格是 0.5，掉落物本身 0.25 见方（半个身位 0.125），再加 0.225 的余量，
     * 保证整只掉落物都在方块外面，不会在下一刻又被判定成「在门里」。</p>
     */
    private static final double EXIT_OFFSET = 0.85;

    /** 出口方向被方块挡住时，往同方向再挪一格的尝试次数。 */
    private static final int MAX_EXIT_SHIFT = 3;

    /** 判定「有方向」的下限，低于它说明实体基本是静止的。 */
    private static final double MIN_MOTION = 1.0E-4;

    private GatewayItemMirrorHelper() {
    }

    public static boolean enabled() {
        return FdevoSettings.endGatewayItemMirror;
    }

    /**
     * 尝试把这只掉落物 / 这名玩家按镜像规则送走。
     *
     * @return 真的搬走了返回 {@code true}（调用方应当把原版 {@code entityInside} 整段取消掉）
     */
    public static boolean tryMirror(ServerLevel level, BlockPos pos, BlockState state,
                                    TheEndGatewayBlockEntity gateway, Entity entity) {
        if (!enabled() || !handled(entity)) {
            return false;
        }
        // 原版在这里也会先看这几点：正在冷却的门不工作，坐在载具里的实体不传送。
        if (gateway.isCoolingDown() || entity.isPassenger() || entity.isVehicle() || !entity.isAlive()) {
            return false;
        }
        // 出口方向：优先用当前动量（丢出去的掉落物、跑动的玩家都有），
        // 玩家站着不动穿门时动量接近 0，退化成本刻位移方向（上一刻位置 → 当前位置）。
        Vec3 exitDirection = exitDirection(entity.getDeltaMovement());
        if (exitDirection == null) {
            exitDirection = exitDirection(new Vec3(entity.getX() - entity.xo,
                    entity.getY() - entity.yo, entity.getZ() - entity.zo));
        }
        if (exitDirection == null) {
            // 完全静止，没有「入口面」可言，交还原版。
            return false;
        }
        // 出口锚点：龙蛋折跃门在存档里记了配对门，直接用「对面门方块」的底边中心，
        // 否则原版 getPortalPosition 会走 findExitPosition 随机 relocate，落点在地板上就镜像不出来。
        BlockPos recordedExit = EggGatewayStore.get(level)
                .gateway(level.dimension().identifier().toString(), pos)
                .flatMap(EggGatewayStore.GatewayEntry::exit)
                .orElse(null);
        // 目标折跃门方块「底边中心」。没连出去的门这里会返回 null（原版会另外找位置生成出口门）。
        Vec3 exitBottomCenter = recordedExit != null
                ? Vec3.atBottomCenterOf(recordedExit)
                : gateway.getPortalPosition(level, pos);
        if (exitBottomCenter == null) {
            return false;
        }
        Vec3 exitPos = findFreeExit(level, BlockPos.containing(exitBottomCenter), exitDirection);
        if (exitPos == null) {
            // 出口那一侧连续几格都被实心方块堵着，交还原版（原版从底边中心出）。
            return false;
        }

        Vec3 motion = entity.getDeltaMovement();
        entity.teleportTo(exitPos.x, exitPos.y, exitPos.z);
        // 把「上一刻位置/朝向」直接对齐到新位置：客户端插值看到的是原地出现，
        // 不会从入口方块一路画到出口，这就是「一碰到门面就从对面穿出」的观感来源。
        entity.setOldPosAndRot();
        // 动量原样带过去：侧面平抛进来的东西还会朝同一方向继续飞。
        entity.setDeltaMovement(motion);
        // 原版传送后也会给实体上冷却，防止连着被传送。
        entity.setPortalCooldown();
        // 门的视觉冷却（光柱闪一下），与原版 entityInside 里的调用一致。
        TheEndGatewayBlockEntity.triggerCooldown(level, pos, state, gateway);
        return true;
    }

    /** 只接管掉落物和玩家；生物、末影珍珠、箭这些仍旧是原版行为。 */
    private static boolean handled(Entity entity) {
        return entity instanceof ItemEntity || entity instanceof ServerPlayer;
    }

    /**
     * 在目标方块外面找一格能放下实体的位置。
     *
     * <p>正常情况就停在 {@link #EXIT_OFFSET} 处；如果那一格被实心方块占着
     * （目标门贴墙或者嵌在方块里），就往同一方向再挪一格，最多试 {@link #MAX_EXIT_SHIFT} 次。
     * 出口被堵死比方向更重要：真的挪不出去就返回 null，让原版从底边中心出。</p>
     */
    private static Vec3 findFreeExit(ServerLevel level, BlockPos exitBlock, Vec3 direction) {
        Vec3 center = Vec3.atCenterOf(exitBlock);
        for (int i = 0; i < MAX_EXIT_SHIFT; i++) {
            Vec3 candidate = center.add(direction.scale(EXIT_OFFSET + i));
            BlockPos candidateBlock = BlockPos.containing(candidate);
            if (level.getBlockState(candidateBlock).getCollisionShape(level, candidateBlock).isEmpty()) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * 由运动方向反推「它从哪个面进来」，返回出口应当偏出去的单位向量。
     *
     * <p>取主轴：竖直方向占优就算上下，否则比 X / Z。运动方向本身不用改，
     * 所以出口方向就是运动方向——从上面掉进去（向下运动）就从下面出来。</p>
     */
    private static Vec3 exitDirection(Vec3 motion) {
        double ax = Math.abs(motion.x);
        double ay = Math.abs(motion.y);
        double az = Math.abs(motion.z);
        if (Math.max(ax, Math.max(ay, az)) < MIN_MOTION) {
            return null;
        }
        if (ay >= ax && ay >= az) {
            return new Vec3(0.0, Math.signum(motion.y), 0.0);
        }
        if (ax >= az) {
            return new Vec3(Math.signum(motion.x), 0.0, 0.0);
        }
        return new Vec3(0.0, 0.0, Math.signum(motion.z));
    }
}
