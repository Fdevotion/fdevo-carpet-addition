package com.fdevo.carpetaddition.helpers.rule.manualOxidation;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.rule.infiniteWaterBottle.InfiniteWaterBottleHelper;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;

/**
 * 「手动氧化铜制方块」：主手拿水瓶、按住潜行、对着**没涂蜡**的铜制方块右键，强制推进一个氧化阶段。
 *
 * <p>为什么走 Fabric 的 {@link UseBlockCallback} 而不是给某个方块加 mixin：26.3 的铜制方块用的是
 * 原版的随机氧化调度（{@code ChangeOverTimeBlock}），没有「玩家主动催熟」的入口；事件层在
 * 右键发生时就能拿到方块、手持物、潜行状态，改一个 blockstate 就够，不需要碰任何原版类。</p>
 *
 * <p>水位判定只看 {@code POTION_CONTENTS} 里的药水是不是 {@link Potions#WATER}：喷溅型 / 滞留型 /
 * 药箭都是别的物品，`getItem() != Items.POTION` 就直接放行给原版。</p>
 *
 * <p>阶段推进用 {@code WeatheringCopper.getNext(Block)}（确定性映射，不是那个带概率的实例方法），
 * 再把原方块状态里的属性逐个抄到新方块上——楼梯的朝向、半砖的上下半、门的开关与铰链位置都要跟着走，
 * 只取 {@code defaultBlockState()} 会把它们重置掉。</p>
 *
 * <p>涂过蜡的方块不生效：{@code HoneycombItem.getWaxed(state)} 命中即表示「还可以涂蜡」，
 * 反过来说命中不到就是已经涂蜡（或本来就不属于可氧化方块），这与原版「涂蜡阻止氧化」的语义一致。</p>
 */
public final class ManualOxidationHelper {

    private ManualOxidationHelper() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(ManualOxidationHelper::onUseBlock);
    }

    private static InteractionResult onUseBlock(
            Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (!FdevoSettings.manualOxidation) {
            return InteractionResult.PASS;
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!isWaterBottle(player.getMainHandItem())) {
            return InteractionResult.PASS;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState next = nextStage(level.getBlockState(pos));
        if (next == null) {
            return InteractionResult.PASS;
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            // 客户端只负责摆手臂与音效预测，真正的方块改动由服务端 setBlock 广播回来。
            return InteractionResult.SUCCESS;
        }

        // 3 = Block.UPDATE_ALL（通知客户端 + 邻居），512 = 原版 setBlock 的默认递归上限。
        serverLevel.setBlock(pos, next, 3, 512);
        boolean kept = InfiniteWaterBottleHelper.keepOnUse(player);
        if (kept) {
            // GENERIC_DRINK 是 Holder<SoundEvent>，BOTTLE_EMPTY 是 SoundEvent，两个重载不能并成一个三元式。
            serverLevel.playSound(null, pos, SoundEvents.GENERIC_DRINK.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
        } else {
            serverLevel.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            consumeBottle(player, serverLevel);
        }
        return InteractionResult.SUCCESS;
    }

    /** @return 下一个氧化阶段的方块状态；不该被这个规则处理时返回 null。 */
    private static BlockState nextStage(BlockState state) {
        Block block = state.getBlock();
        if (!(block instanceof WeatheringCopper)) {
            return null;
        }
        if (HoneycombItem.getWaxed(state).isEmpty()) {
            // 已经涂蜡（氧化被永久锁死），或者根本不是可涂蜡的铜块。
            return null;
        }
        Optional<Block> nextBlock = WeatheringCopper.getNext(block);
        if (nextBlock.isEmpty()) {
            // 已经是 oxidized，没有下一个阶段。
            return null;
        }
        BlockState next = nextBlock.get().defaultBlockState();
        for (Property<?> property : state.getProperties()) {
            if (next.hasProperty(property)) {
                next = copyProperty(next, property, state);
            }
        }
        return next;
    }

    private static <T extends Comparable<T>> BlockState copyProperty(
            BlockState target, Property<T> property, BlockState source) {
        return target.setValue(property, source.getValue(property));
    }

    private static boolean isWaterBottle(ItemStack stack) {
        if (stack.getItem() != Items.POTION) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.WATER);
    }

    /** 生存模式消耗这瓶水并留下玻璃瓶；创造模式不扣（和自动补种那条规则的取舍一致）。 */
    private static void consumeBottle(Player player, ServerLevel level) {
        if (player.getAbilities().instabuild) {
            return;
        }
        player.getMainHandItem().shrink(1);
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (!player.getInventory().add(bottle)) {
            player.spawnAtLocation(level, bottle);
        }
    }
}
