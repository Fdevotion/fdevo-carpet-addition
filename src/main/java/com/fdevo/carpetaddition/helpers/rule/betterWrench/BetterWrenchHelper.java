package com.fdevo.carpetaddition.helpers.rule.betterWrench;

import carpet.helpers.BlockRotator;
import com.fdevo.carpetaddition.FdevoSettings;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * 更好的扳手：副手拿镐子、主手空手右键，把方块转个方向。
 *
 * <p>先走 Carpet 的 {@link BlockRotator#flipBlock}——也就是 {@code /carpet flippinCactus} 那套规则
 * （楼梯、台阶、栏杆、原木切轴、朝上朝下的方块按视线反着转等）。它认不出来的方块，再走本类自己
 * 的「通用方向轮换」：只要方块带朝向类属性（{@code facing} / {@code axis} / {@code rotation}），
 * 就按固定的顺序转一格。这样箱子、熔炉、漏斗、活塞、栅栏门、告示牌这些「有方向但 Carpet 不转」
 * 的方块也能扳。</p>
 *
 * <p>触发条件是<b>副手镐子 + 主手空手</b>，不需要潜行；旋转只在服务端做，客户端只负责摆手臂。</p>
 */
public final class BetterWrenchHelper {

    private BetterWrenchHelper() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(BetterWrenchHelper::onUseBlock);
    }

    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        // 只在主手空手那一次生效；副手镐子的 use 走不到这里（Fabric 的 use 事件按手各发一次）。
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!FdevoSettings.betterWrench) {
            return InteractionResult.PASS;
        }
        if (player.isSpectator() || !player.getAbilities().mayBuild) {
            return InteractionResult.PASS;
        }
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.is(ItemTags.PICKAXES)) {
            return InteractionResult.PASS;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return InteractionResult.PASS;
        }

        // 旋转结果要在两侧保持一致，但真正改方块只能在服务端做：
        // flipBlock 内部会直接 setBlock，客户端调用等于「本地预测改方块」，会被服务端打回来。
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        boolean rotated = BlockRotator.flipBlock(state, level, player, hand, hit);
        if (!rotated) {
            rotated = rotateAnyDirectional(state, level, pos);
        }
        if (!rotated) {
            // 完全不带方向的方块：放行，让原版照常处理。
            return InteractionResult.PASS;
        }

        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.0F, 0.95F);
        // 26.3 的 swing 要三个参数：手、动画组件、是否重置攻击冷却。
        player.swing(hand, SwingAnimation.DEFAULT, false);
        return InteractionResult.SUCCESS_SERVER;
    }

    /**
     * 通用方向轮换：找方块状态里第一个「朝向类」属性，把它转到下一个值。
     *
     * <p>支持的属性：{@code facing}（六向 / 水平四向 / 漏斗五向）、{@code axis}（原木三轴）、
     * {@code rotation}（0–15 的十六向，比如告示牌、旗帜）。</p>
     */
    private static boolean rotateAnyDirectional(BlockState state, Level level, BlockPos pos) {
        BlockState rotated = nextState(state);
        if (rotated == null) {
            return false;
        }
        level.setBlock(pos, rotated, 1026);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static BlockState nextState(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            String name = property.getName();
            Class<?> valueClass = property.getValueClass();
            if (valueClass == Direction.class && name.contains("facing")) {
                Property<Direction> facing = (Property<Direction>) property;
                return state.setValue(facing, nextDirection(state.getValue(facing)));
            }
            if (valueClass == Direction.Axis.class) {
                Property<Direction.Axis> axis = (Property<Direction.Axis>) property;
                return state.setValue(axis, nextAxis(state.getValue(axis)));
            }
            if (valueClass == Integer.class && name.equals("rotation")) {
                return stepQuarter((Property<Integer>) property, state);
            }
        }
        return null;
    }

    /** 十六向属性（告示牌 / 旗帜的 {@code rotation}）按四分之一圈步进。 */
    private static BlockState stepQuarter(Property<Integer> property, BlockState state) {
        List<Integer> values = property.getPossibleValues();
        if (values.isEmpty()) {
            return null;
        }
        int index = values.indexOf(state.getValue(property));
        int step = Math.max(1, values.size() / 4);
        return state.setValue(property, values.get((index + step) % values.size()));
    }

    /** 水平四向按顺时针转；朝上 / 朝下的方块落到北 / 南，这样多按几次也能转出去。 */
    private static Direction nextDirection(Direction current) {
        if (current.getAxis().isHorizontal()) {
            return current.getClockWise();
        }
        return current == Direction.UP ? Direction.NORTH : Direction.SOUTH;
    }

    /** 原木三轴按 Y → X → Z → Y 轮换，跟 Carpet 的轴切换顺序一致。 */
    private static Direction.Axis nextAxis(Direction.Axis current) {
        return switch (current) {
            case Y -> Direction.Axis.X;
            case X -> Direction.Axis.Z;
            case Z -> Direction.Axis.Y;
        };
    }
}
