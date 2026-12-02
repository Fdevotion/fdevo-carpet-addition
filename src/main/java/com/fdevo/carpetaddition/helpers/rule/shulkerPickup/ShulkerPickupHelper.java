package com.fdevo.carpetaddition.helpers.rule.shulkerPickup;

import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

/**
 * 方块掉落物直接进物品栏（移植自 carpet-org-addition 的 blockDropsDirectlyEnterInventory）。
 *
 * <p>挖掉方块时产生的那几摞掉落物不走「生成物品实体 → 玩家走过去捡」，而是按下面的顺序落地：</p>
 * <ol>
 *   <li>背包里**有同种物品**的潜影盒，且那一摞没满 —— 合并进去，保持同类堆在一起；</li>
 *   <li>背包里**空着**的潜影盒 —— 放进它的第一格；</li>
 *   <li>玩家背包 —— 原版 {@link Inventory#add(ItemStack)}；</li>
 *   <li>背包也满了 —— 交回原版，掉落物照常掉在地上。</li>
 * </ol>
 *
 * <p>只认**普通潜影盒**（{@code minecraft:shulker_box}）：染色潜影盒是另外的物品，天然被排除；
 * 改过名的（带 {@code minecraft:custom_name}）也一律跳过，免得把东西塞进玩家的「命名盒子」里。</p>
 *
 * <p>改动范围只有物品栈的 {@code minecraft:container} 组件 —— 盒子的位置、名字、染色、锁、耐久都不动；
 * 盒子被掏空时把组件删掉，跟普通空盒一致。</p>
 */
public final class ShulkerPickupHelper {

    /** 潜影盒内部是 3×9 共 27 格。 */
    private static final int SLOTS = 27;

    /** 当前正在挖方块的玩家；只在这段同步调用期间有值，挖完就清掉。 */
    private static final ThreadLocal<ServerPlayer> BREAKING = new ThreadLocal<>();

    private ShulkerPickupHelper() {
    }

    /** 进入「某个玩家正在挖方块」的上下文。 */
    public static void beginBreaking(ServerPlayer player) {
        BREAKING.set(player);
    }

    /** 退出上下文。 */
    public static void endBreaking() {
        BREAKING.remove();
    }

    /** 当前正在挖方块的玩家，没有就返回 {@code null}。 */
    public static ServerPlayer breakingPlayer() {
        return BREAKING.get();
    }

    /**
     * 把一摞掉落物按「同种盒子 → 空盒子 → 背包」的顺序塞进玩家身上。
     *
     * @param inventory 玩家背包
     * @param stack     待塞的物品栈，会被就地扣减
     * @return 塞不下的剩余部分（可能是空栈，表示全部塞进去了）
     */
    public static ItemStack store(Inventory inventory, ItemStack stack) {
        if (stack.isEmpty() || isShulkerBox(stack)) {
            return stack;
        }
        mergeIntoBoxes(inventory, stack);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        fillEmptyBoxes(inventory, stack);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        inventory.add(stack);
        return stack;
    }

    /** 只塞进「已经有同种物品、且那一摞没满」的盒子。 */
    private static void mergeIntoBoxes(Inventory inventory, ItemStack incoming) {
        int size = inventory.getContainerSize();
        for (int slot = 0; slot < size && !incoming.isEmpty(); slot++) {
            ItemStack box = inventory.getItem(slot);
            if (!isEligibleBox(box)) {
                continue;
            }
            List<ItemStack> inner = read(box);
            boolean touched = false;
            for (int i = 0; i < inner.size() && !incoming.isEmpty(); i++) {
                ItemStack existing = inner.get(i);
                if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, incoming)) {
                    continue;
                }
                int room = existing.getMaxStackSize() - existing.getCount();
                if (room <= 0) {
                    continue;
                }
                int moved = Math.min(room, incoming.getCount());
                existing.setCount(existing.getCount() + moved);
                incoming.shrink(moved);
                touched = true;
            }
            if (touched) {
                write(inventory, slot, box, inner);
            }
        }
    }

    /** 只塞进「完全空着」的盒子。 */
    private static void fillEmptyBoxes(Inventory inventory, ItemStack incoming) {
        int size = inventory.getContainerSize();
        for (int slot = 0; slot < size && !incoming.isEmpty(); slot++) {
            ItemStack box = inventory.getItem(slot);
            if (!isEligibleBox(box)) {
                continue;
            }
            List<ItemStack> inner = read(box);
            if (inner.stream().anyMatch(existing -> !existing.isEmpty())) {
                continue;
            }
            int moved = Math.min(incoming.getMaxStackSize(), incoming.getCount());
            inner.set(0, incoming.copyWithCount(moved));
            incoming.shrink(moved);
            write(inventory, slot, box, inner);
        }
    }

    /** 普通潜影盒、没改过名。 */
    private static boolean isEligibleBox(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.SHULKER_BOX) && !stack.has(DataComponents.CUSTOM_NAME);
    }

    private static boolean isShulkerBox(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
                && blockItem.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock;
    }

    private static List<ItemStack> read(ItemStack box) {
        NonNullList<ItemStack> contents = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ItemContainerContents container = box.get(DataComponents.CONTAINER);
        if (container != null) {
            container.copyInto(contents);
        }
        return contents;
    }

    private static void write(Inventory inventory, int slot, ItemStack box, List<ItemStack> contents) {
        if (contents.stream().allMatch(ItemStack::isEmpty)) {
            box.remove(DataComponents.CONTAINER);
        } else {
            box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
        }
        inventory.setItem(slot, box);
    }
}
